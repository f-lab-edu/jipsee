import { act, renderHook } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import type { BuildingSearchResult } from "@/entities/building/model/buildingSearchResult";
import { useSearchInPlace } from "@/pages/search/model/useSearchInPlace";

const fetchResult = vi.hoisted(() => vi.fn());

vi.mock("@/entities/building/api/fetchBuildingSearchResult", () => ({
	fetchBuildingSearchResult: fetchResult,
}));

interface Pending {
	keyword: string;
	signal: AbortSignal;
	resolve: (result: BuildingSearchResult) => void;
}

const building = {
	id: "11440-망원동-12-3",
	name: "망원 한강 아파트",
	lotAddress: "서울 마포구 망원동 1",
	latestNewJeonseMonth: null,
};
const found: BuildingSearchResult = {
	kind: "found",
	buildings: [building],
	hasNext: false,
};
const noResult: BuildingSearchResult = {
	kind: "found",
	buildings: [],
	hasNext: false,
};
let pending: Pending[] = [];

function goTo(keyword: string) {
	window.history.replaceState(
		null,
		"",
		`/search?keyword=${encodeURIComponent(keyword)}`,
	);
}

function renderSearch(keyword = "망원동", result = found) {
	goTo(keyword);

	return renderHook(() =>
		useSearchInPlace({ initialKeyword: keyword, initialResult: result }),
	);
}

beforeEach(() => {
	pending = [];
	fetchResult.mockReset();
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

describe("useSearchInPlace", () => {
	it("서버가 준 검색어와 결과로 시작하고 주소가 같으면 조회하지 않으며 다시 시도는 제공하지 않음", () => {
		const { result } = renderSearch();

		expect(result.current.keyword).toBe("망원동");
		expect(result.current.result).toBe(found);
		expect(result.current.retry).toBeUndefined();
		expect(fetchResult).not.toHaveBeenCalled();
	});

	it("제출하면 주소와 제목을 바꾸고 맨 위로 스크롤한 뒤 응답을 결과 영역에 반영함", async () => {
		const { result } = renderSearch();
		const lengthBefore = window.history.length;

		act(() => result.current.submit(" 합정동 "));

		expect(window.location.search).toBe(
			`?keyword=${encodeURIComponent("합정동")}`,
		);
		expect(window.history.length).toBe(lengthBefore + 1);
		expect(document.title).toBe("합정동 검색 결과 | 집씨");
		expect(window.scrollTo).toHaveBeenCalledWith(0, 0);
		expect(result.current.keyword).toBe("합정동");
		expect(result.current.result).toBe(found);

		await act(async () => pending[0].resolve(noResult));

		expect(result.current.result).toBe(noResult);
		expect(result.current.resultKeyword).toBe("합정동");
		expect(fetchResult).toHaveBeenCalledWith("합정동", expect.any(AbortSignal));
	});

	it("같은 검색어를 다시 제출하면 기록 항목을 추가하지 않음", () => {
		const { result } = renderSearch();
		const lengthBefore = window.history.length;

		act(() => result.current.submit("망원동"));

		expect(window.history.length).toBe(lengthBefore);
	});

	it("공백뿐인 검색어는 제출하지 않음", () => {
		const { result } = renderSearch();

		act(() => result.current.submit("   "));

		expect(fetchResult).not.toHaveBeenCalled();
		expect(result.current.keyword).toBe("망원동");
	});

	it("응답이 429이면 결과 영역을 tooManyRequests로 바꾸고 이전 결과를 남기지 않으며 주소와 검색어는 제출한 값임", async () => {
		const { result } = renderSearch();

		act(() => result.current.submit("합정동"));
		await act(async () => pending[0].resolve({ kind: "tooManyRequests" }));

		expect(result.current.result).toEqual({ kind: "tooManyRequests" });
		expect(result.current.keyword).toBe("합정동");
		expect(window.location.search).toBe(
			`?keyword=${encodeURIComponent("합정동")}`,
		);
	});

	it("요청마다 이전 요청을 중단하고 마지막 요청의 응답만 반영함", async () => {
		const { result } = renderSearch();

		act(() => result.current.submit("합정동"));
		act(() => result.current.submit("연남동"));

		expect(pending[0].signal.aborted).toBe(true);

		await act(async () => pending[1].resolve(noResult));
		await act(async () => pending[0].resolve(found));

		expect(result.current.result).toBe(noResult);
		expect(result.current.keyword).toBe("연남동");
		expect(window.location.search).toBe(
			`?keyword=${encodeURIComponent("연남동")}`,
		);
		expect(document.title).toBe("연남동 검색 결과 | 집씨");
	});

	it("제자리 조회가 일어난 뒤에는 다시 시도가 같은 검색어로 요청을 다시 보냄", async () => {
		const { result } = renderSearch();

		act(() => result.current.submit("합정동"));
		await act(async () => pending[0].resolve({ kind: "failed" }));

		expect(result.current.retry).toBeDefined();

		act(() => result.current.retry?.());

		expect(fetchResult).toHaveBeenCalledTimes(2);
		expect(pending[1].keyword).toBe("합정동");
	});

	it("뒤로 가기와 앞으로 가기는 그 주소의 검색어로 다시 조회하고 제목을 바꿈", async () => {
		const { result } = renderSearch();

		act(() => {
			goTo("합정동");
			window.dispatchEvent(new PopStateEvent("popstate"));
		});

		expect(pending[0].keyword).toBe("합정동");
		expect(document.title).toBe("합정동 검색 결과 | 집씨");

		await act(async () => pending[0].resolve(noResult));

		expect(result.current.keyword).toBe("합정동");
		expect(result.current.result).toBe(noResult);
	});

	it("마운트할 때 주소의 검색어가 서버가 준 검색어와 다르면 주소의 검색어로 조회하고 제목을 바꿈", async () => {
		goTo("합정동");
		const { result } = renderHook(() =>
			useSearchInPlace({ initialKeyword: "망원동", initialResult: found }),
		);

		expect(pending.at(-1)?.keyword).toBe("합정동");
		expect(document.title).toBe("합정동 검색 결과 | 집씨");

		await act(async () => pending.at(-1)?.resolve(noResult));

		expect(result.current.keyword).toBe("합정동");
		expect(result.current.result).toBe(noResult);
	});

	it("마운트가 해제되면 진행 중인 요청을 중단함", () => {
		const { result, unmount } = renderSearch();

		act(() => result.current.submit("합정동"));
		unmount();

		expect(pending[0].signal.aborted).toBe(true);
	});
});
