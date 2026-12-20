import { describe, expect, it } from "vitest";
import { toDealMonthRange } from "@/entities/building/lib/toDealMonthRange";
import type { BuildingDeal } from "@/entities/building/model/buildingDeal";

const deal: BuildingDeal = {
	id: "jeonse-1",
	month: { year: 2024, month: 3 },
	type: "jeonse",
	contract: "new",
	exclusiveArea: 42,
	amount: 25000,
	monthlyRent: null,
	cancelled: false,
};

describe("toDealMonthRange", () => {
	it("가장 이른 계약 년월부터 가장 늦은 계약 년월까지를 반환함", () => {
		const deals = [
			{ ...deal, id: "a", month: { year: 2025, month: 11 } },
			{ ...deal, id: "b", month: { year: 2023, month: 7 } },
			{ ...deal, id: "c", month: { year: 2026, month: 2 } },
		];

		expect(toDealMonthRange(deals)).toEqual({
			from: { year: 2023, month: 7 },
			to: { year: 2026, month: 2 },
		});
	});

	it("거래가 1건이면 시작과 종료가 같은 년월임", () => {
		expect(toDealMonthRange([deal])).toEqual({
			from: { year: 2024, month: 3 },
			to: { year: 2024, month: 3 },
		});
	});
});
