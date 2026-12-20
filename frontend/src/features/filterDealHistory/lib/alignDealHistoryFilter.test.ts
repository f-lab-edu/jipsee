import { describe, expect, it } from "vitest";
import { alignDealHistoryFilter } from "@/features/filterDealHistory/lib/alignDealHistoryFilter";
import { mixedDeals } from "@/features/filterDealHistory/lib/dealHistoryFixtures";
import { toDealHistoryFilterDefaults } from "@/features/filterDealHistory/lib/toDealHistoryFilterDefaults";

const defaults = toDealHistoryFilterDefaults(mixedDeals);

describe("alignDealHistoryFilter", () => {
	it("시작 년월을 종료 년월보다 늦게 고르면 종료 년월을 시작 년월과 같게 맞춤", () => {
		const aligned = alignDealHistoryFilter(
			{ ...defaults, from: { year: 2026, month: 1 } },
			"from",
		);

		expect(aligned.to).toEqual({ year: 2026, month: 1 });
	});

	it("종료 년월을 시작 년월보다 이르게 고르면 시작 년월을 종료 년월과 같게 맞춤", () => {
		const aligned = alignDealHistoryFilter(
			{ ...defaults, to: { year: 2020, month: 1 } },
			"to",
		);

		expect(aligned.from).toEqual({ year: 2020, month: 1 });
	});

	it("최소를 최대보다 크게 넣으면 최대를 최소와 같게 맞추고 최대를 최소보다 작게 넣으면 최소를 최대와 같게 맞춤", () => {
		expect(
			alignDealHistoryFilter(
				{ ...defaults, amountMin: 5000, amountMax: 1000 },
				"amountMin",
			),
		).toMatchObject({ amountMin: 5000, amountMax: 5000 });
		expect(
			alignDealHistoryFilter(
				{ ...defaults, amountMin: 5000, amountMax: 1000 },
				"amountMax",
			),
		).toMatchObject({ amountMin: 1000, amountMax: 1000 });
	});

	it("역전되지 않았거나 한쪽이 빈 칸이면 값을 바꾸지 않음", () => {
		const filter = { ...defaults, amountMin: 1000, amountMax: null };

		expect(alignDealHistoryFilter(filter, "amountMin")).toEqual(filter);
		expect(alignDealHistoryFilter(defaults, "from")).toEqual(defaults);
	});
});
