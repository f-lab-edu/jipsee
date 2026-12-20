import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { getNearbyDeals } from "@/entities/building/api/getNearbyDeals";

const jeonseCondition = { period: 12, type: "jeonse" } as const;
const wolseCondition = { period: 24, type: "wolse" } as const;
const id = "11440-망원동-12-3";

describe("getNearbyDeals", () => {
	const fetchMock = vi.fn();
	const data = {
		deals: [
			{
				id: 7,
				buildingId: "11440-망원동-20-1",
				type: "wolse",
				buildingName: "한강빌라",
				month: { year: 2026, month: 7 },
				contract: "new",
				exclusiveArea: 40,
				amount: 1000,
				monthlyRent: 60,
			},
		],
		hasNext: true,
		totalCount: 21,
	};

	beforeEach(() => {
		vi.stubEnv("API_URL", "http://backend.test/");
		fetchMock.mockReset();
		vi.stubGlobal("fetch", fetchMock);
	});

	afterEach(() => {
		vi.unstubAllEnvs();
		vi.unstubAllGlobals();
	});

	it("기간, 유형, 페이지를 쿼리로 백엔드를 조회하고 data 필드를 found로 반환함", async () => {
		fetchMock.mockResolvedValue(Response.json({ data }));

		const result = await getNearbyDeals(id, wolseCondition, 1);

		expect(fetchMock.mock.calls[0][0]).toBe(
			`http://backend.test/buildings/${encodeURIComponent(id)}/nearby-deals?period=24&type=wolse&page=1`,
		);
		expect(result).toEqual({ kind: "found", ...data });
	});

	it("page를 생략하면 0번 페이지를 조회함", async () => {
		fetchMock.mockResolvedValue(Response.json({ data }));

		await getNearbyDeals(id, jeonseCondition);

		expect(fetchMock.mock.calls[0][0]).toBe(
			`http://backend.test/buildings/${encodeURIComponent(id)}/nearby-deals?period=12&type=jeonse&page=0`,
		);
	});

	it("거래가 0건인 응답은 거래 없는 found로 반환함", async () => {
		const empty = { deals: [], hasNext: false, totalCount: 0 };
		fetchMock.mockResolvedValue(Response.json({ data: empty }));

		expect(await getNearbyDeals(id, jeonseCondition)).toEqual({
			kind: "found",
			...empty,
		});
	});

	it.each([400, 404, 429, 500])(
		"%s 응답이면 거래 없음이 아니라 failed를 반환함",
		async (status) => {
			fetchMock.mockResolvedValue(Response.json({}, { status }));

			expect(await getNearbyDeals(id, jeonseCondition)).toEqual({
				kind: "failed",
			});
		},
	);

	it("호출에 실패하면 failed를 반환함", async () => {
		fetchMock.mockRejectedValue(new Error("network"));

		expect(await getNearbyDeals(id, jeonseCondition)).toEqual({
			kind: "failed",
		});
	});

	it("API_URL이 없고 목업에 없는 건물이면 거래 없는 found를 반환함", async () => {
		vi.stubEnv("API_URL", "");

		expect(await getNearbyDeals("11440-망원동-999-9", jeonseCondition)).toEqual(
			{ kind: "found", deals: [], hasNext: false, totalCount: 0 },
		);
		expect(fetchMock).not.toHaveBeenCalled();
	});
});
