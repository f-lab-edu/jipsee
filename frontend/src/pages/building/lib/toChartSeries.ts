import type { ChartDeal } from "@/pages/building/model/chartDeal";
import type { ChartSeries } from "@/pages/building/model/chartSeries";

const dealTypes: ChartDeal["dealType"][] = ["sale", "jeonse"];

export function toChartSeries(chartDeals: ChartDeal[]): ChartSeries[] {
	return dealTypes.flatMap((dealType) => {
		const points = chartDeals
			.filter((chartDeal) => chartDeal.dealType === dealType)
			.reverse()
			.sort(
				(first, second) =>
					first.deal.month.year * 12 +
					first.deal.month.month -
					(second.deal.month.year * 12 + second.deal.month.month),
			);

		if (points.length === 0) {
			return [];
		}

		return [
			{
				dealType,
				line: points.filter(({ deal }) => !deal.cancelled),
				points,
			},
		];
	});
}
