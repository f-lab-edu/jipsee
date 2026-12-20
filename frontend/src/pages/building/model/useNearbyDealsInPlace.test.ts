import { act, renderHook } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import type { NearbyDealsCondition } from "@/entities/building/model/nearbyDealsCondition";
import type { NearbyDealsLookupResult } from "@/entities/building/model/nearbyDealsLookupResult";
import { useNearbyDealsInPlace } from "@/pages/building/model/useNearbyDealsInPlace";

const fetchResult = vi.hoisted(() => vi.fn());

vi.mock("@/entities/building/api/fetchNearbyDealsResult", () => ({
	fetchNearbyDealsResult: fetchResult,
}));

interface Pending {
	condition: NearbyDealsCondition;
	signal: AbortSignal;
	resolve: (result: NearbyDealsLookupResult) => void;
}

const buildingId = "11440-망원동-12-3";
const buildingPath = `/buildings/${encodeURIComponent(buildingId)}`;
const initialCondition: NearbyDealsCondition = { period: 12, type: "jeonse" };
const initialResult: NearbyDealsLookupResult = {
	kind: "found",
	deals: [],
	hasNext: false,
	totalCount: 0,
};
const otherResult: NearbyDealsLookupResult = {
	kind: "found",
	deals: [],
	hasNext: true,
	totalCount: 30,
};
let pending: Pending[] = [];

function goTo(query: string) {
	window.history.replaceState(null, "", `${buildingPath}?${query}`);
}

function renderNearby(query = "period=12&type=jeonse") {
	goTo(query);

	return renderHook(() =>
		useNearbyDealsInPlace({ buildingId, initialCondition, initialResult }),
	);
}

beforeEach(() => {
	pending = [];
	fetchResult.mockReset();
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

describe("useNearbyDealsInPlace", () => {
	it("서버가 준 조건과 결과로 시작하고 주소가 같으면 조회하지 않으며 다시 시도는 제공하지 않음", () => {
		const { result } = renderNearby();

		expect(result.current.condition).toEqual(initialCondition);
		expect(result.current.result).toBe(initialResult);
		expect(result.current.retry).toBeUndefined();
		expect(fetchResult).not.toHaveBeenCalled();
	});

	it("조건을 바꾸면 거래 이력 필터 쿼리를 유지한 주소로 바꾸고 응답을 영역에 반영함", async () => {
		const { result } = renderNearby("period=12&type=jeonse&dealAreas=84");
		const lengthBefore = window.history.length;

		act(() => result.current.change({ period: 24 }));

		expect(window.location.search).toBe("?period=24&type=jeonse&dealAreas=84");
		expect(window.history.length).toBe(lengthBefore + 1);
		expect(result.current.condition).toEqual({ period: 24, type: "jeonse" });
		expect(fetchResult).toHaveBeenCalledWith(
			buildingId,
			{ period: 24, type: "jeonse" },
			expect.any(AbortSignal),
		);

		await act(async () => pending[0].resolve(otherResult));

		expect(result.current.result).toBe(otherResult);
	});

	it("새 주소가 현재 주소와 같으면 기록 항목을 추가하지 않음", () => {
		const { result } = renderNearby();
		const lengthBefore = window.history.length;

		act(() => result.current.change({ period: 12 }));

		expect(window.history.length).toBe(lengthBefore);
	});

	it("응답이 429이면 영역을 tooManyRequests로 바꾸고 다시 시도는 같은 조건으로 요청을 다시 보냄", async () => {
		const { result } = renderNearby();

		act(() => result.current.change({ type: "wolse" }));
		await act(async () => pending[0].resolve({ kind: "tooManyRequests" }));

		expect(result.current.result).toEqual({ kind: "tooManyRequests" });
		expect(result.current.retry).toBeDefined();

		act(() => result.current.retry?.());

		expect(pending[1].condition).toEqual({ period: 12, type: "wolse" });
	});

	it("요청마다 이전 요청을 중단하고 마지막 요청의 응답만 반영함", async () => {
		const { result } = renderNearby();

		act(() => result.current.change({ period: 24 }));
		act(() => result.current.change({ type: "wolse" }));

		expect(pending[0].signal.aborted).toBe(true);

		await act(async () => pending[1].resolve(otherResult));
		await act(async () => pending[0].resolve(initialResult));

		expect(result.current.result).toBe(otherResult);
		expect(result.current.condition).toEqual({ period: 24, type: "wolse" });
		expect(window.location.search).toBe("?period=24&type=wolse");
	});

	it("뒤로 가기와 앞으로 가기는 그 주소의 조건으로 다시 조회함", async () => {
		const { result } = renderNearby();

		act(() => {
			goTo("period=6&type=wolse");
			window.dispatchEvent(new PopStateEvent("popstate"));
		});

		expect(pending[0].condition).toEqual({ period: 6, type: "wolse" });

		await act(async () => pending[0].resolve(otherResult));

		expect(result.current.condition).toEqual({ period: 6, type: "wolse" });
		expect(result.current.result).toBe(otherResult);
	});

	it("다른 페이지로 이동하는 popstate는 무시함", () => {
		renderNearby();

		act(() => {
			window.history.replaceState(null, "", "/search?keyword=a");
			window.dispatchEvent(new PopStateEvent("popstate"));
		});

		expect(fetchResult).not.toHaveBeenCalled();
	});

	it("마운트할 때 주소의 조건이 서버가 준 조건과 다르면 주소의 조건으로 조회함", async () => {
		const { result } = renderNearby("period=24&type=wolse");

		expect(pending.at(-1)?.condition).toEqual({ period: 24, type: "wolse" });

		await act(async () => pending.at(-1)?.resolve(otherResult));

		expect(result.current.condition).toEqual({ period: 24, type: "wolse" });
		expect(result.current.result).toBe(otherResult);
	});
});
