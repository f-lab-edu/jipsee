import { describe, expect, it } from "vitest";
import { mixedDeals } from "@/features/filterDealHistory/lib/dealHistoryFixtures";
import { toDealHistoryFilterDefaults } from "@/features/filterDealHistory/lib/toDealHistoryFilterDefaults";
import { toDealHistoryFilterQuery } from "@/features/filterDealHistory/lib/toDealHistoryFilterQuery";

const defaults = toDealHistoryFilterDefaults(mixedDeals);

describe("toDealHistoryFilterQuery", () => {
	it("기본값과 같은 항목은 쓰지 않음", () => {
		expect(
			toDealHistoryFilterQuery(
				defaults,
				defaults,
				new URLSearchParams(),
			).toString(),
		).toBe("");
	});

	it("기본값과 다른 항목만 쓰고 세 칩을 모두 끄면 빈 값으로 씀", () => {
		const query = toDealHistoryFilterQuery(
			{
				...defaults,
				from: { year: 2024, month: 1 },
				types: [],
				areas: [59.8, 84],
				amountMin: 1000,
			},
			defaults,
			new URLSearchParams(),
		);

		expect(query.toString()).toBe(
			"dealFrom=2024-01&dealTypes=&dealAreas=59.8%2C84&dealAmountMin=1000",
		);
	});

	it("거래 이력 필터가 아닌 쿼리 키는 유지하고 이전 필터 키는 지움", () => {
		const query = toDealHistoryFilterQuery(
			defaults,
			defaults,
			new URLSearchParams("period=6&type=wolse&dealAreas=84"),
		);

		expect(query.toString()).toBe("period=6&type=wolse");
	});
});
