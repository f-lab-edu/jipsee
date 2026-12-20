import { describe, expect, it } from "vitest";
import { countChangedFilterItems } from "@/features/filterDealHistory/lib/countChangedFilterItems";
import { mixedDeals } from "@/features/filterDealHistory/lib/dealHistoryFixtures";
import { toDealHistoryFilterDefaults } from "@/features/filterDealHistory/lib/toDealHistoryFilterDefaults";

const defaults = toDealHistoryFilterDefaults(mixedDeals);

describe("countChangedFilterItems", () => {
	it("모든 항목이 기본값이면 0을 반환함", () => {
		expect(countChangedFilterItems(defaults, defaults)).toBe(0);
	});

	it("기간과 금액을 바꾸면 항목 수 2를 반환하고 시작과 종료를 함께 바꿔도 기간은 1개로 셈", () => {
		expect(
			countChangedFilterItems(
				{
					...defaults,
					from: { year: 2024, month: 1 },
					to: { year: 2025, month: 1 },
					amountMin: 1000,
					amountMax: 2000,
				},
				defaults,
			),
		).toBe(2);
	});

	it("구분과 면적을 바꾸면 각각 1개로 셈", () => {
		expect(
			countChangedFilterItems(
				{ ...defaults, types: ["sale"], areas: [84] },
				defaults,
			),
		).toBe(2);
	});
});
