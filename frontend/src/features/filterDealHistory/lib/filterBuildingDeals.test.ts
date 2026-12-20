import { describe, expect, it } from "vitest";
import { mixedDeals } from "@/features/filterDealHistory/lib/dealHistoryFixtures";
import { filterBuildingDeals } from "@/features/filterDealHistory/lib/filterBuildingDeals";
import { toDealHistoryFilterDefaults } from "@/features/filterDealHistory/lib/toDealHistoryFilterDefaults";

const defaults = toDealHistoryFilterDefaults(mixedDeals);

function idsOf(filter: Parameters<typeof filterBuildingDeals>[1]) {
	return filterBuildingDeals(mixedDeals, filter).map((deal) => deal.id);
}

describe("filterBuildingDeals", () => {
	it("기본값이면 거래 전체를 반환함", () => {
		expect(idsOf(defaults)).toEqual([
			"sale-1",
			"jeonse-1",
			"wolse-1",
			"jeonse-2",
		]);
	});

	it("계약 년월이 시작 년월부터 종료 년월까지인 거래만 반환함", () => {
		expect(
			idsOf({
				...defaults,
				from: { year: 2024, month: 3 },
				to: { year: 2025, month: 1 },
			}),
		).toEqual(["jeonse-1", "wolse-1"]);
	});

	it("꺼진 유형의 거래를 제외하고 세 유형을 모두 끄면 0건임", () => {
		expect(idsOf({ ...defaults, types: ["jeonse"] })).toEqual([
			"jeonse-1",
			"jeonse-2",
		]);
		expect(idsOf({ ...defaults, types: [] })).toEqual([]);
	});

	it("고른 전용면적의 거래만 반환함", () => {
		expect(idsOf({ ...defaults, areas: [84] })).toEqual([
			"wolse-1",
			"jeonse-2",
		]);
	});

	it("금액이 최소 이상, 최대 이하인 거래만 반환하고 월세는 보증금으로 비교하며 빈 칸 쪽은 조건 없음임", () => {
		expect(idsOf({ ...defaults, amountMin: 5000, amountMax: 30000 })).toEqual([
			"jeonse-1",
			"wolse-1",
		]);
		expect(idsOf({ ...defaults, amountMin: 40000 })).toEqual([
			"sale-1",
			"jeonse-2",
		]);
		expect(idsOf({ ...defaults, amountMax: 5000 })).toEqual(["wolse-1"]);
	});

	it("여러 항목을 바꾸면 모든 조건을 동시에 만족하는 거래만 반환함", () => {
		expect(
			idsOf({
				...defaults,
				types: ["jeonse", "wolse"],
				areas: [84],
				amountMin: 10000,
			}),
		).toEqual(["jeonse-2"]);
	});
});
