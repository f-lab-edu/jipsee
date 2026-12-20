import { act, renderHook } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { useLoadMoreBuildings } from "@/features/loadMoreBuildings/model/useLoadMoreBuildings";

async function loadMoreOnce(
	response: Response,
): Promise<{ status: string; nextPage: number; fetchMock: typeof fetch }> {
	const fetchMock = vi.fn().mockResolvedValue(response);
	vi.stubGlobal("fetch", fetchMock);
	const { result } = renderHook(() =>
		useLoadMoreBuildings({
			keyword: "망원동",
			initialBuildings: [],
			initialHasNext: true,
		}),
	);

	await act(async () => {
		await result.current.loadMore();
	});

	return {
		status: result.current.status,
		nextPage: result.current.nextPage,
		fetchMock,
	};
}

describe("useLoadMoreBuildings", () => {
	afterEach(() => {
		vi.unstubAllGlobals();
	});

	it("응답 상태가 429이면 상태가 tooManyRequests가 되고 같은 페이지를 유지함", async () => {
		const result = await loadMoreOnce(new Response(null, { status: 429 }));

		expect(result.status).toBe("tooManyRequests");
		expect(result.nextPage).toBe(1);
	});

	it("응답 상태가 500이면 상태가 error가 되고 같은 페이지를 유지함", async () => {
		const result = await loadMoreOnce(new Response(null, { status: 500 }));

		expect(result.status).toBe("error");
		expect(result.nextPage).toBe(1);
	});
});
