import { describe, expect, it } from "vitest";
import type { BuildingDeal } from "@/entities/building/model/buildingDeal";
import { toChartLabel } from "@/pages/building/lib/toChartLabel";
import type { ChartDeal } from "@/pages/building/model/chartDeal";

const deal: BuildingDeal = {
	id: "jeonse-1",
	month: { year: 2026, month: 8 },
	type: "jeonse",
	contract: "new",
	exclusiveArea: 42,
	amount: 25000,
	monthlyRent: null,
	cancelled: false,
};
const jeonse: ChartDeal = { deal, dealType: "jeonse" };
const sale: ChartDeal = { deal: { ...deal, type: "sale" }, dealType: "sale" };

describe("toChartLabel", () => {
	it("전세와 매매 건수를 세어 문구를 만듦", () => {
		const chartDeals = [jeonse, jeonse, jeonse, jeonse, sale, sale];

		expect(toChartLabel(chartDeals)).toBe(
			"거래 금액 점 그래프, 전세 4건, 매매 2건",
		);
	});
});
