import { describe, expect, it } from "vitest";
import type { BuildingDeal } from "@/entities/building/model/buildingDeal";
import { toChartSeries } from "@/pages/building/lib/toChartSeries";
import type { ChartDeal } from "@/pages/building/model/chartDeal";

const base: BuildingDeal = {
	id: "jeonse-1",
	month: { year: 2025, month: 1 },
	type: "jeonse",
	contract: "new",
	exclusiveArea: 42,
	amount: 25000,
	monthlyRent: null,
	cancelled: false,
};

function toChartDeal(deal: BuildingDeal): ChartDeal {
	return { deal, dealType: deal.type === "sale" ? "sale" : "jeonse" };
}

function ids(chartDeals: ChartDeal[]): string[] {
	return chartDeals.map(({ deal }) => deal.id);
}

describe("toChartSeries", () => {
	it("매매와 전세를 유형별 시리즈로 나누고 거래가 없는 유형은 만들지 않음", () => {
		const sale = toChartDeal({ ...base, id: "sale-1", type: "sale" });
		const jeonse = toChartDeal(base);

		expect(
			toChartSeries([jeonse, sale]).map(({ dealType }) => dealType),
		).toEqual(["sale", "jeonse"]);
		expect(toChartSeries([jeonse]).map(({ dealType }) => dealType)).toEqual([
			"jeonse",
		]);
		expect(toChartSeries([])).toEqual([]);
	});

	it("선은 계약 년월 순서로 잇고 해제 거래는 점에만 포함함", () => {
		const latest = toChartDeal({
			...base,
			id: "a",
			month: { year: 2026, month: 3 },
		});
		const cancelled = toChartDeal({
			...base,
			id: "b",
			month: { year: 2025, month: 6 },
			cancelled: true,
		});
		const earliest = toChartDeal({
			...base,
			id: "c",
			month: { year: 2024, month: 9 },
		});

		const [series] = toChartSeries([latest, cancelled, earliest]);

		expect(ids(series.line)).toEqual(["c", "a"]);
		expect(ids(series.points)).toEqual(["c", "b", "a"]);
	});

	it("같은 계약 년월의 같은 유형 거래는 서버 반환 순서의 역순으로 잇음", () => {
		const first = toChartDeal({ ...base, id: "first" });
		const second = toChartDeal({ ...base, id: "second" });
		const third = toChartDeal({ ...base, id: "third" });

		const [series] = toChartSeries([first, second, third]);

		expect(ids(series.line)).toEqual(["third", "second", "first"]);
	});
});
