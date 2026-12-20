import { act, renderHook } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { useLoadMoreNearbyDeals } from "@/features/loadMoreBuildings/model/useLoadMoreNearbyDeals";

const condition = { period: 12, type: "jeonse" } as const;

async function loadMoreOnce(response: Response) {
	vi.stubGlobal("fetch", vi.fn().mockResolvedValue(response));
	const { result } = renderHook(() =>
		useLoadMoreNearbyDeals({
			buildingId: "11440-망원동-12-3",
			condition,
			initialDeals: [],
			initialHasNext: true,
		}),
	);

	await act(async () => {
		await result.current.loadMore();
	});

	return { status: result.current.status, nextPage: result.current.nextPage };
}

describe("useLoadMoreNearbyDeals", () => {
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
