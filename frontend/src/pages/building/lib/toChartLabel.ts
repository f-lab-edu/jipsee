import { dealChartCopy } from "@/pages/building/config/dealChartCopy";
import type { ChartDeal } from "@/pages/building/model/chartDeal";

export function toChartLabel(chartDeals: ChartDeal[]): string {
	const jeonseCount = chartDeals.filter(
		({ dealType }) => dealType === "jeonse",
	).length;
	const saleCount = chartDeals.length - jeonseCount;

	return `${dealChartCopy.label}, ${dealChartCopy.jeonse} ${jeonseCount}${dealChartCopy.countUnit}, ${dealChartCopy.sale} ${saleCount}${dealChartCopy.countUnit}`;
}
