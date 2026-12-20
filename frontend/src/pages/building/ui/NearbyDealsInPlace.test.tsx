import { act, fireEvent, render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import type { NearbyDeal } from "@/entities/building/model/nearbyDeal";
import type { NearbyDealsCondition } from "@/entities/building/model/nearbyDealsCondition";
import type { NearbyDealsLookupResult } from "@/entities/building/model/nearbyDealsLookupResult";
import { NearbyDealsInPlaceContext } from "@/pages/building/model/nearbyDealsInPlaceContext";
import { useNearbyDealsInPlace } from "@/pages/building/model/useNearbyDealsInPlace";
import NearbyDealsSection from "@/pages/building/ui/NearbyDealsSection";

const fetchResult = vi.hoisted(() => vi.fn());
const router = vi.hoisted(() => ({ refresh: vi.fn() }));

vi.mock("@/entities/building/api/fetchNearbyDealsResult", () => ({
	fetchNearbyDealsResult: fetchResult,
}));

vi.mock("next/navigation", () => ({
	useRouter: () => router,
	usePathname: () => window.location.pathname,
	useSearchParams: () => new URLSearchParams(window.location.search),
}));

vi.stubGlobal(
	"ResizeObserver",
	class {
		observe() {}
		unobserve() {}
		disconnect() {}
	},
);

interface Pending {
	condition: NearbyDealsCondition;
	signal: AbortSignal;
	resolve: (result: NearbyDealsLookupResult) => void;
}

const buildingId = "11440-망원동-12-3";
const buildingPath = `/buildings/${encodeURIComponent(buildingId)}`;
const initialCondition: NearbyDealsCondition = { period: 12, type: "jeonse" };
function dealNamed(id: number, buildingName: string): NearbyDeal {
	return {
		id,
		buildingId: `11440-망원동-20-${id}`,
		type: "jeonse",
		buildingName,
		month: { year: 2026, month: 7 },
		contract: "new",
		exclusiveArea: 40,
		amount: 24000,
		monthlyRent: null,
	};
}

const initialResult: NearbyDealsLookupResult = {
	kind: "found",
	deals: [dealNamed(1, "한강빌라")],
	hasNext: false,
	totalCount: 3,
};
const otherResult: NearbyDealsLookupResult = {
	kind: "found",
	deals: [dealNamed(2, "달빛빌라")],
	hasNext: false,
	totalCount: 30,
};
const tooManyRequestsTitle = "요청이 많아요. 잠시 후 다시 시도해 주세요";
let pending: Pending[] = [];

function goTo(query: string) {
	window.history.replaceState(null, "", `${buildingPath}?${query}`);
}

interface HarnessProps {
	result: NearbyDealsLookupResult;
}

function Harness({ result: serverResult }: HarnessProps) {
	const inPlace = useNearbyDealsInPlace({
		buildingId,
		initialCondition,
		initialResult: serverResult,
	});
	const { condition, resultCondition, restoring, result, change, retry } =
		inPlace;

	return (
		<NearbyDealsInPlaceContext.Provider value={{ change, retry }}>
			<NearbyDealsSection
				layout="mobile"
				buildingId={buildingId}
				condition={condition}
				resultCondition={resultCondition}
				restoring={restoring}
				result={result}
				rentDealBaseMonth={null}
			/>
		</NearbyDealsInPlaceContext.Provider>
	);
}

function renderNearby(
	query = "period=12&type=jeonse",
	result: NearbyDealsLookupResult = initialResult,
) {
	goTo(query);

	return render(<Harness result={result} />);
}

function choose(name: string, option: string) {
	fireEvent.click(screen.getByRole("combobox", { name }));
	fireEvent.click(screen.getByRole("option", { name: option }));
}

function periodText() {
	return screen.getByRole("combobox", { name: "기간" }).textContent;
}

function typeText() {
	return screen.getByRole("combobox", { name: "유형" }).textContent;
}

beforeEach(() => {
	pending = [];
	fetchResult.mockReset();
	router.refresh.mockReset();
	fetchResult.mockImplementation(
		(_id: string, condition: NearbyDealsCondition, signal: AbortSignal) =>
			new Promise<NearbyDealsLookupResult>((resolve, reject) => {
				pending.push({ condition, signal, resolve });
				signal.addEventListener("abort", () =>
					reject(new DOMException("aborted", "AbortError")),
				);
			}),
	);
});

describe("주변 거래 제자리 조회", () => {
	it("서버가 준 조건과 결과를 그대로 보여 주고 주소가 같으면 조회하지 않음", () => {
		renderNearby();

		expect(periodText()).toContain("12개월");
		expect(screen.getByText("3건")).toBeTruthy();
		expect(fetchResult).not.toHaveBeenCalled();
	});

	it("조건을 바꾸면 다른 쿼리를 유지한 주소로 바꾸고 응답이 오면 건수를 바꿈", async () => {
		renderNearby("period=12&type=jeonse&dealAreas=84");
		const lengthBefore = window.history.length;

		choose("기간", "24개월");

		expect(window.location.search).toBe("?period=24&type=jeonse&dealAreas=84");
		expect(window.history.length).toBe(lengthBefore + 1);
		expect(periodText()).toContain("24개월");
		expect(pending[0].condition).toEqual({ period: 24, type: "jeonse" });

		await act(async () => pending[0].resolve(otherResult));

		expect(screen.getByText("30건")).toBeTruthy();
		expect(screen.getByText("달빛빌라")).toBeTruthy();
		expect(screen.queryByText("한강빌라")).toBeNull();
	});

	it("조건을 바꾸고 응답이 오기 전에는 이전 결과를 그대로 두고 응답이 오면 새 조건의 거래로 바뀜", async () => {
		renderNearby();

		choose("기간", "24개월");

		expect(screen.getByText("한강빌라")).toBeTruthy();
		expect(screen.queryByText("달빛빌라")).toBeNull();

		await act(async () => pending[0].resolve(otherResult));

		expect(screen.getByText("달빛빌라")).toBeTruthy();
		expect(screen.queryByText("한강빌라")).toBeNull();
	});

	it("응답이 429이면 요청 많음 안내를 보여 주고 다시 시도는 페이지를 새로 요청하지 않고 같은 조건으로 조회함", async () => {
		renderNearby();

		choose("유형", "월세");
		await act(async () => pending[0].resolve({ kind: "tooManyRequests" }));

		expect(screen.getAllByText(tooManyRequestsTitle).length).toBeGreaterThan(0);

		fireEvent.click(screen.getAllByRole("button", { name: "다시 시도" })[0]);

		expect(router.refresh).not.toHaveBeenCalled();
		expect(pending[1].condition).toEqual({ period: 12, type: "wolse" });

		await act(async () => pending[1].resolve(otherResult));

		expect(screen.queryByText(tooManyRequestsTitle)).toBeNull();
		expect(screen.getByText("30건")).toBeTruthy();
	});

	it("연속으로 바꾸면 이전 요청을 중단하고 마지막 요청의 응답만 보여 줌", async () => {
		renderNearby();

		choose("기간", "24개월");
		choose("유형", "월세");

		expect(pending[0].signal.aborted).toBe(true);

		await act(async () => pending[1].resolve(otherResult));
		await act(async () => pending[0].resolve(initialResult));

		expect(screen.getByText("30건")).toBeTruthy();
		expect(periodText()).toContain("24개월");
		expect(typeText()).toContain("월세");
		expect(window.location.search).toBe("?period=24&type=wolse");
	});

	it("뒤로 가기와 앞으로 가기는 그 주소의 조건으로 다시 조회함", async () => {
		renderNearby();

		act(() => {
			goTo("period=6&type=wolse");
			window.dispatchEvent(new PopStateEvent("popstate"));
		});

		expect(pending[0].condition).toEqual({ period: 6, type: "wolse" });

		await act(async () => pending[0].resolve(otherResult));

		expect(periodText()).toContain("6개월");
		expect(typeText()).toContain("월세");
		expect(screen.getByText("30건")).toBeTruthy();
	});

	it("마운트할 때 주소의 조건이 서버가 준 조건과 다르면 주소의 조건으로 조회함", async () => {
		renderNearby("period=24&type=wolse");

		expect(pending.at(-1)?.condition).toEqual({ period: 24, type: "wolse" });

		await act(async () => pending.at(-1)?.resolve(otherResult));

		expect(periodText()).toContain("24개월");
		expect(typeText()).toContain("월세");
		expect(screen.getByText("30건")).toBeTruthy();
	});

	it("마운트할 때 주소의 조건이 달라 다시 조회하는 동안 이전 조건의 거래 대신 스켈레톤만 보여 주고 응답이 오면 거래로 바뀜", async () => {
		renderNearby("period=24&type=wolse");

		expect(screen.getByTestId("result-skeleton")).toBeTruthy();
		expect(screen.queryByText("한강빌라")).toBeNull();
		expect(screen.queryByText("3건")).toBeNull();
		expect(periodText()).toContain("24개월");

		await act(async () => pending.at(-1)?.resolve(otherResult));

		expect(screen.queryByTestId("result-skeleton")).toBeNull();
		expect(screen.getByText("달빛빌라")).toBeTruthy();
	});

	it("주소와 서버가 준 조건이 같으면 스켈레톤을 보여 주지 않고, 조건을 바꾸는 조회 중에는 이전 결과를 유지함", async () => {
		renderNearby();

		expect(screen.queryByTestId("result-skeleton")).toBeNull();

		choose("기간", "24개월");

		expect(screen.queryByTestId("result-skeleton")).toBeNull();
		expect(screen.getByText("한강빌라")).toBeTruthy();

		await act(async () => pending.at(-1)?.resolve(otherResult));
	});

	it("서버가 처음 준 결과가 오류이면 다시 시도는 페이지를 새로 요청하고 서버가 새 결과를 주면 화면이 바뀜", () => {
		const { rerender } = renderNearby("period=12&type=jeonse", {
			kind: "failed",
		});

		fireEvent.click(screen.getAllByRole("button", { name: "다시 시도" })[0]);

		expect(router.refresh).toHaveBeenCalledTimes(1);
		expect(fetchResult).not.toHaveBeenCalled();

		rerender(<Harness result={initialResult} />);

		expect(screen.getByText("한강빌라")).toBeTruthy();
		expect(screen.queryByRole("button", { name: "다시 시도" })).toBeNull();
	});

	it("화면이 사라지면 진행 중인 요청을 중단함", () => {
		const { unmount } = renderNearby();

		choose("기간", "24개월");
		unmount();

		expect(pending[0].signal.aborted).toBe(true);
	});
});
