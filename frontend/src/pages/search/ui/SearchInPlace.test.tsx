import { act, fireEvent, render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import type { BuildingSearchResult } from "@/entities/building/model/buildingSearchResult";
import SearchInPlace from "@/pages/search/ui/SearchInPlace";

const fetchResult = vi.hoisted(() => vi.fn());
const router = vi.hoisted(() => ({ refresh: vi.fn() }));

vi.mock("@/entities/building/api/fetchBuildingSearchResult", () => ({
	fetchBuildingSearchResult: fetchResult,
}));

vi.mock("next/navigation", () => ({
	useRouter: () => router,
	usePathname: () => "/search",
	useSearchParams: () => new URLSearchParams(window.location.search),
}));

interface Pending {
	keyword: string;
	signal: AbortSignal;
	resolve: (result: BuildingSearchResult) => void;
}

const found: BuildingSearchResult = {
	kind: "found",
	buildings: [
		{
			id: "11440-망원동-12-3",
			name: "망원 한강 아파트",
			lotAddress: "서울 마포구 망원동 1",
			latestNewJeonseMonth: null,
		},
	],
	hasNext: false,
};
const noResult: BuildingSearchResult = {
	kind: "found",
	buildings: [],
	hasNext: false,
};
const noResultTestId = "no-result-desktop";
const tooManyRequestsTitle = "요청이 많아요. 잠시 후 다시 시도해 주세요";
const errorTitle = "일시적인 오류가 발생했어요";
const tooShortGuide = "검색어를 2자 이상 입력해 주세요";
let pending: Pending[] = [];

function goTo(keyword: string) {
	window.history.replaceState(
		null,
		"",
		`/search?keyword=${encodeURIComponent(keyword)}`,
	);
}

function renderSearch(initialKeyword = "망원동", urlKeyword = initialKeyword) {
	goTo(urlKeyword);

	return render(
		<SearchInPlace
			key={initialKeyword}
			keyword={initialKeyword}
			result={found}
			baseMonth={null}
			session={null}
		/>,
	);
}

function submit(value: string) {
	const input = screen.getAllByLabelText("건물 검색")[0];

	fireEvent.change(input, { target: { value } });
	fireEvent.submit(input.closest("form") as HTMLFormElement);
}

function currentKeyword() {
	return new URLSearchParams(window.location.search).get("keyword");
}

beforeEach(() => {
	pending = [];
	fetchResult.mockReset();
	router.refresh.mockReset();
	fetchResult.mockImplementation(
		(keyword: string, signal: AbortSignal) =>
			new Promise<BuildingSearchResult>((resolve, reject) => {
				pending.push({ keyword, signal, resolve });
				signal.addEventListener("abort", () =>
					reject(new DOMException("aborted", "AbortError")),
				);
			}),
	);
	vi.stubGlobal("scrollTo", vi.fn());
	document.title = "초기 제목";
});

describe("SearchInPlace", () => {
	it("서버가 준 결과를 그대로 보여 주고 주소가 같으면 조회하지 않음", () => {
		renderSearch();

		expect(screen.getAllByText("망원 한강 아파트").length).toBeGreaterThan(0);
		expect(fetchResult).not.toHaveBeenCalled();
	});

	it("제출하면 주소와 제목을 바꾸고 응답이 오면 결과 영역을 바꿈", async () => {
		renderSearch();

		submit(" 합정동 ");

		expect(currentKeyword()).toBe("합정동");
		expect(document.title).toBe("합정동 검색 결과 | 집씨");
		expect(window.scrollTo).toHaveBeenCalledWith(0, 0);

		await act(async () => pending[0].resolve(noResult));

		expect(screen.getByTestId(noResultTestId)).toBeTruthy();
		expect(screen.queryByText("망원 한강 아파트")).toBeNull();
	});

	it("같은 검색어를 다시 제출하면 기록 항목을 추가하지 않음", () => {
		renderSearch();
		const lengthBefore = window.history.length;

		submit("망원동");

		expect(window.history.length).toBe(lengthBefore);
	});

	it("공백뿐인 검색어는 조회하지 않음", () => {
		renderSearch();

		submit("   ");

		expect(fetchResult).not.toHaveBeenCalled();
		expect(currentKeyword()).toBe("망원동");
	});

	it("응답이 429이면 이전 결과를 지우고 요청 많음 안내를 보여 주며 제출한 검색어를 유지함", async () => {
		renderSearch();

		submit("합정동");
		await act(async () => pending[0].resolve({ kind: "tooManyRequests" }));

		expect(screen.getAllByText(tooManyRequestsTitle).length).toBeGreaterThan(0);
		expect(screen.queryByText("망원 한강 아파트")).toBeNull();
		expect(currentKeyword()).toBe("합정동");
	});

	it("응답이 2자 미만 거절이면 검색창에 오류 줄과 검색 안내를 보여 줌", async () => {
		renderSearch();

		submit("합");
		await act(async () => pending[0].resolve({ kind: "queryTooShort" }));

		expect(screen.getAllByText(tooShortGuide).length).toBeGreaterThan(0);
	});

	it("다시 시도를 누르면 페이지를 다시 요청하지 않고 같은 검색어로 BFF만 다시 호출함", async () => {
		renderSearch();

		submit("합정동");
		await act(async () => pending[0].resolve({ kind: "tooManyRequests" }));
		fireEvent.click(screen.getAllByRole("button", { name: "다시 시도" })[0]);

		expect(router.refresh).not.toHaveBeenCalled();
		expect(fetchResult).toHaveBeenCalledTimes(2);
		expect(pending[1].keyword).toBe("합정동");

		await act(async () => pending[1].resolve(noResult));

		expect(screen.getByTestId(noResultTestId)).toBeTruthy();
	});

	it("연결 실패 응답이면 오류 안내를 보여 주고 다시 시도로 회복함", async () => {
		renderSearch();

		submit("합정동");
		await act(async () => pending[0].resolve({ kind: "failed" }));

		expect(screen.getAllByText(errorTitle).length).toBeGreaterThan(0);

		fireEvent.click(screen.getAllByRole("button", { name: "다시 시도" })[0]);
		await act(async () => pending[1].resolve(noResult));

		expect(screen.queryByText(errorTitle)).toBeNull();
		expect(screen.getByTestId(noResultTestId)).toBeTruthy();
	});

	it("서버가 처음 준 결과가 오류이면 다시 시도는 페이지를 새로 요청하고 서버가 새 결과를 주면 화면이 바뀜", () => {
		goTo("망원동");
		const { rerender } = render(
			<SearchInPlace
				keyword="망원동"
				result={{ kind: "failed" }}
				baseMonth={null}
				session={null}
			/>,
		);

		fireEvent.click(screen.getAllByRole("button", { name: "다시 시도" })[0]);

		expect(router.refresh).toHaveBeenCalledTimes(1);
		expect(fetchResult).not.toHaveBeenCalled();

		rerender(
			<SearchInPlace
				keyword="망원동"
				result={found}
				baseMonth={null}
				session={null}
			/>,
		);

		expect(screen.getAllByText("망원 한강 아파트").length).toBeGreaterThan(0);
		expect(screen.queryByText(errorTitle)).toBeNull();
	});

	it("연속 제출하면 이전 요청을 중단하고 마지막 요청의 응답만 보여 줌", async () => {
		renderSearch();

		submit("합정동");
		submit("연남동");

		expect(pending[0].signal.aborted).toBe(true);

		await act(async () => pending[1].resolve(noResult));
		await act(async () => pending[0].resolve(found));

		expect(screen.getByTestId(noResultTestId)).toBeTruthy();
		expect(currentKeyword()).toBe("연남동");
		expect(document.title).toBe("연남동 검색 결과 | 집씨");
	});

	it("뒤로 가기와 앞으로 가기는 그 주소의 검색어로 다시 조회하고 제목을 바꿈", async () => {
		renderSearch();

		act(() => {
			goTo("합정동");
			window.dispatchEvent(new PopStateEvent("popstate"));
		});

		expect(pending[0].keyword).toBe("합정동");
		expect(document.title).toBe("합정동 검색 결과 | 집씨");

		await act(async () => pending[0].resolve(noResult));

		expect(screen.getByTestId(noResultTestId)).toBeTruthy();
	});

	it("마운트할 때 주소의 검색어가 서버가 준 검색어와 다르면 주소의 검색어로 조회함", async () => {
		renderSearch("망원동", "합정동");

		expect(pending.at(-1)?.keyword).toBe("합정동");
		expect(document.title).toBe("합정동 검색 결과 | 집씨");

		await act(async () => pending.at(-1)?.resolve(noResult));

		expect(screen.getByTestId(noResultTestId)).toBeTruthy();
	});

	it("마운트할 때 주소의 검색어가 달라 다시 조회하는 동안 이전 결과 대신 스켈레톤만 보여 주고 응답이 오면 결과로 바뀜", async () => {
		renderSearch("망원동", "합정동");

		expect(screen.getByTestId("result-skeleton")).toBeTruthy();
		expect(screen.queryByText("망원 한강 아파트")).toBeNull();

		await act(async () => pending.at(-1)?.resolve(noResult));

		expect(screen.queryByTestId("result-skeleton")).toBeNull();
		expect(screen.getByTestId(noResultTestId)).toBeTruthy();
	});

	it("주소와 서버가 준 검색어가 같으면 스켈레톤을 보여 주지 않음", () => {
		renderSearch();

		expect(screen.queryByTestId("result-skeleton")).toBeNull();
		expect(screen.getAllByText("망원 한강 아파트").length).toBeGreaterThan(0);
	});

	it("제출로 조회하는 동안에는 스켈레톤 없이 이전 결과를 유지함", async () => {
		renderSearch();

		submit("합정동");

		expect(screen.queryByTestId("result-skeleton")).toBeNull();
		expect(screen.getAllByText("망원 한강 아파트").length).toBeGreaterThan(0);

		await act(async () => pending.at(-1)?.resolve(noResult));
	});

	it("뒤로 가기로 조회하는 동안에는 스켈레톤 없이 이전 결과를 유지함", async () => {
		renderSearch();

		act(() => {
			goTo("합정동");
			window.dispatchEvent(new PopStateEvent("popstate"));
		});

		expect(screen.queryByTestId("result-skeleton")).toBeNull();
		expect(screen.getAllByText("망원 한강 아파트").length).toBeGreaterThan(0);

		await act(async () => pending.at(-1)?.resolve(noResult));
	});

	it("검색 주소가 아닌 곳으로 이동하면 뒤로 가기 신호를 무시함", () => {
		renderSearch();

		act(() => {
			window.history.replaceState(null, "", "/");
			window.dispatchEvent(new PopStateEvent("popstate"));
		});

		expect(fetchResult).not.toHaveBeenCalled();
	});

	it("화면이 사라지면 진행 중인 요청을 중단함", () => {
		const { unmount } = renderSearch();

		submit("합정동");
		unmount();

		expect(pending[0].signal.aborted).toBe(true);
	});
});
