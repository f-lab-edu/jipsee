import { afterEach, describe, expect, it, vi } from "vitest";
import { fetchNearbyDealsPage } from "@/entities/building/api/fetchNearbyDealsPage";
import { nearbyDealsOptions } from "@/entities/building/config/nearbyDealsOptions";

const condition = nearbyDealsOptions.defaultCondition;

describe("fetchNearbyDealsPage", () => {
	afterEach(() => {
		vi.unstubAllGlobals();
	});

	it("건물 id를 경로에, 조건과 페이지를 쿼리에 담아 요청하고 응답 본문을 반환함", async () => {
		const body = { deals: [], hasNext: false, totalCount: 0 };
		const fetchMock = vi.fn().mockResolvedValue(Response.json(body));
		vi.stubGlobal("fetch", fetchMock);

		const result = await fetchNearbyDealsPage(
			"11440-망원동-12-3",
			{ period: 24, type: "wolse" },
			2,
		);

		expect(fetchMock).toHaveBeenCalledWith(
			`/api/buildings/${encodeURIComponent("11440-망원동-12-3")}/nearby-deals?period=24&type=wolse&page=2`,
		);
		expect(result).toEqual(body);
	});

	it("응답이 실패이면 오류를 던짐", async () => {
		vi.stubGlobal(
			"fetch",
			vi.fn().mockResolvedValue(new Response(null, { status: 502 })),
		);

		await expect(
			fetchNearbyDealsPage("11440-망원동-12-3", condition, 1),
		).rejects.toThrow();
	});
});
