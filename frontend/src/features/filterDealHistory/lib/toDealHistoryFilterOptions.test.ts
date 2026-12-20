import { describe, expect, it } from "vitest";
import { mixedDeals } from "@/features/filterDealHistory/lib/dealHistoryFixtures";
import { toDealHistoryFilterOptions } from "@/features/filterDealHistory/lib/toDealHistoryFilterOptions";

describe("toDealHistoryFilterOptions", () => {
	it("년도는 가장 이른 거래 년도부터 가장 늦은 거래 년도까지 모두 포함하고 면적은 중복 없이 오름차순으로 반환함", () => {
		expect(toDealHistoryFilterOptions(mixedDeals)).toEqual({
			years: [2023, 2024, 2025],
			areas: [59.8, 84],
		});
	});
});
