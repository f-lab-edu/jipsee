import { describe, expect, it } from "vitest";
import { mixedDeals } from "@/features/filterDealHistory/lib/dealHistoryFixtures";
import { toDealHistoryFilterDefaults } from "@/features/filterDealHistory/lib/toDealHistoryFilterDefaults";

describe("toDealHistoryFilterDefaults", () => {
	it("기간은 가장 이른 거래 년월부터 가장 늦은 거래 년월까지이고 구분은 세 유형 모두이며 면적과 금액은 조건 없음임", () => {
		expect(toDealHistoryFilterDefaults(mixedDeals)).toEqual({
			from: { year: 2023, month: 5 },
			to: { year: 2025, month: 6 },
			types: ["sale", "jeonse", "wolse"],
			areas: [],
			amountMin: null,
			amountMax: null,
		});
	});
});
