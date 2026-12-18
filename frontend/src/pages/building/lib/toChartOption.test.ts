import { describe, expect, it } from "vitest";
import type { BuildingDeal } from "@/entities/building/model/buildingDeal";
import { toChartDeals } from "@/pages/building/lib/toChartDeals";
import { toChartOption } from "@/pages/building/lib/toChartOption";
import { toChartSeries } from "@/pages/building/lib/toChartSeries";
import type { DealChartColors } from "@/pages/building/model/dealChartColors";

const colors: DealChartColors = {
	jeonse: "#0000ff",
	sale: "#ffaa00",
	layer: "#ffffff",
	grid: "#dddddd",
	label: "#888888",
};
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
const range = { from: { year: 2024, month: 1 }, to: { year: 2025, month: 12 } };

type ScatterData = {
	value: number[];
	itemStyle: Record<string, unknown>;
	tooltipLines: string[];
};
type OptionDataZoom = { type: string; preventDefaultMouseMove?: boolean };
type OptionSeries = {
	type: string;
	symbol?: string;
	symbolRotate?: number;
	data: ScatterData[];
};

function toOption(deals: BuildingDeal[]) {
	const chartDeals = toChartDeals(deals);
	const option = toChartOption(
		toChartSeries(chartDeals),
		range,
		colors,
		"mobile",
	);

	return option as {
		series: OptionSeries[];
		xAxis: { min: number; max: number };
		dataZoom: OptionDataZoom[];
	};
}

describe("toChartOption", () => {
	it("전세는 원, 매매는 45도 돌린 사각형으로 그림", () => {
		const { series } = toOption([
			base,
			{ ...base, id: "sale-1", type: "sale" },
		]);
		const scatters = series.filter(({ type }) => type === "scatter");

		expect(
			scatters.map(({ symbol, symbolRotate }) => [symbol, symbolRotate]),
		).toEqual([
			["rect", 45],
			["circle", 0],
		]);
	});

	it("갱신은 굵은 테두리, 해제는 점선 테두리로 그림", () => {
		const { series } = toOption([
			{ ...base, id: "a", contract: "renewal" },
			{ ...base, id: "b", cancelled: true },
		]);
		const scatter = series.find(({ type }) => type === "scatter");
		const styles = scatter?.data.map(({ itemStyle }) => itemStyle) ?? [];
		const renewal = styles.find(({ borderType }) => borderType === undefined);
		const cancelled = styles.find(({ borderType }) => borderType === "dotted");

		expect(renewal?.borderWidth).toBe(3);
		expect(cancelled?.borderWidth).toBe(2);
	});

	it("선은 해제 거래를 제외하고 점은 해제 거래를 포함함", () => {
		const { series } = toOption([base, { ...base, id: "b", cancelled: true }]);

		expect(series.find(({ type }) => type === "line")?.data).toHaveLength(1);
		expect(series.find(({ type }) => type === "scatter")?.data).toHaveLength(2);
	});

	it("가로축은 시작 년월 1일부터 종료 년월의 다음 달 1일까지임", () => {
		const { xAxis } = toOption([base]);

		expect(xAxis.min).toBe(new Date(2024, 0, 1).getTime());
		expect(xAxis.max).toBe(new Date(2026, 0, 1).getTime());
	});

	it("월세 거래는 시리즈에 포함하지 않음", () => {
		const { series } = toOption([{ ...base, type: "wolse", monthlyRent: 50 }]);

		expect(series).toEqual([]);
	});

	it("확대 제스처가 세로 스크롤을 막지 않도록 이동 중 기본 동작을 막지 않음", () => {
		const { dataZoom } = toOption([base]);

		expect(
			dataZoom.find(({ type }) => type === "inside")?.preventDefaultMouseMove,
		).toBe(false);
	});
});
