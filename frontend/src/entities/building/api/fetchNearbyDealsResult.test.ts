import { afterEach, describe, expect, it, vi } from "vitest";
import { fetchNearbyDealsResult } from "@/entities/building/api/fetchNearbyDealsResult";

const condition = { period: 12, type: "jeonse" } as const;

function stubFetch(response: Response) {
	const fetchMock = vi.fn().mockResolvedValue(response);
	vi.stubGlobal("fetch", fetchMock);

	return fetchMock;
}

describe("fetchNearbyDealsResult", () => {
	afterEach(() => {
		vi.unstubAllGlobals();
	});

	it("조건과 page 0을 쿼리에 담아 신호와 함께 요청하고 200이면 found를 반환함", async () => {
		const body = { deals: [], hasNext: false, totalCount: 0 };
		const fetchMock = stubFetch(Response.json(body));
		const { signal } = new AbortController();

		const result = await fetchNearbyDealsResult(
			"11440-망원동-1",
			condition,
			signal,
		);

		expect(fetchMock).toHaveBeenCalledWith(
			"/api/buildings/11440-%EB%A7%9D%EC%9B%90%EB%8F%99-1/nearby-deals?period=12&type=jeonse&page=0",
			{ signal },
		);
		expect(result).toEqual({ kind: "found", ...body });
	});

	it("429이면 tooManyRequests를, 그 밖의 실패 응답과 연결 실패는 failed를 반환함", async () => {
		const { signal } = new AbortController();

		stubFetch(new Response(null, { status: 429 }));
		expect(await fetchNearbyDealsResult("a", condition, signal)).toEqual({
			kind: "tooManyRequests",
		});

		stubFetch(new Response(null, { status: 502 }));
		expect(await fetchNearbyDealsResult("a", condition, signal)).toEqual({
			kind: "failed",
		});

		vi.stubGlobal("fetch", vi.fn().mockRejectedValue(new TypeError("network")));
		expect(await fetchNearbyDealsResult("a", condition, signal)).toEqual({
			kind: "failed",
		});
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
			fetchNearbyDealsResult("a", condition, controller.signal),
		).rejects.toBe(abortError);
	});
});
