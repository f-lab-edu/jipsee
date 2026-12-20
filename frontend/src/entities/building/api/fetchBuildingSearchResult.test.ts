import { afterEach, describe, expect, it, vi } from "vitest";
import { fetchBuildingSearchResult } from "@/entities/building/api/fetchBuildingSearchResult";

function stubFetch(response: Response) {
	const fetchMock = vi.fn().mockResolvedValue(response);
	vi.stubGlobal("fetch", fetchMock);

	return fetchMock;
}

describe("fetchBuildingSearchResult", () => {
	afterEach(() => {
		vi.unstubAllGlobals();
	});

	it("검색어와 page 0을 쿼리에 담아 신호와 함께 요청하고 200이면 found를 반환함", async () => {
		const body = { buildings: [], hasNext: false };
		const fetchMock = stubFetch(Response.json(body));
		const { signal } = new AbortController();

		const result = await fetchBuildingSearchResult("망원 동", signal);

		expect(fetchMock).toHaveBeenCalledWith(
			"/api/buildings/search?keyword=%EB%A7%9D%EC%9B%90+%EB%8F%99&page=0",
			{ signal },
		);
		expect(result).toEqual({ kind: "found", ...body });
	});

	it("400이고 코드가 KEYWORD_TOO_SHORT이면 queryTooShort를 반환함", async () => {
		stubFetch(Response.json({ code: "KEYWORD_TOO_SHORT" }, { status: 400 }));

		expect(
			await fetchBuildingSearchResult("망", new AbortController().signal),
		).toEqual({ kind: "queryTooShort" });
	});

	it("429이면 tooManyRequests를 반환함", async () => {
		stubFetch(new Response(null, { status: 429 }));

		expect(
			await fetchBuildingSearchResult("망원동", new AbortController().signal),
		).toEqual({ kind: "tooManyRequests" });
	});

	it("502와 그 밖의 400은 failed를 반환함", async () => {
		stubFetch(Response.json({ code: "SEARCH_FAILED" }, { status: 502 }));
		expect(
			await fetchBuildingSearchResult("망원동", new AbortController().signal),
		).toEqual({ kind: "failed" });

		stubFetch(Response.json({ code: "OTHER" }, { status: 400 }));
		expect(
			await fetchBuildingSearchResult("망원동", new AbortController().signal),
		).toEqual({ kind: "failed" });
	});

	it("연결에 실패하면 failed를 반환함", async () => {
		vi.stubGlobal("fetch", vi.fn().mockRejectedValue(new TypeError("network")));

		expect(
			await fetchBuildingSearchResult("망원동", new AbortController().signal),
		).toEqual({ kind: "failed" });
	});

	it("요청이 중단되면 오류를 그대로 던짐", async () => {
		const controller = new AbortController();
		const abortError = new DOMException("aborted", "AbortError");
		vi.stubGlobal(
			"fetch",
			vi.fn().mockImplementation(async () => {
				controller.abort();
				throw abortError;
			}),
		);

		await expect(
			fetchBuildingSearchResult("망원동", controller.signal),
		).rejects.toBe(abortError);
	});
});
