import type { EChartsCoreOption } from "echarts/core";
import { formatAmount } from "@/entities/building/lib/formatAmount";
import { dealChartStyles } from "@/pages/building/config/dealChartStyles";
import { toChartMarkerKind } from "@/pages/building/lib/toChartMarkerKind";
import { toChartTooltip } from "@/pages/building/lib/toChartTooltip";
import { toYearMonthTimestamp } from "@/pages/building/lib/toYearMonthTimestamp";
import type { ChartDeal } from "@/pages/building/model/chartDeal";
import type { ChartSeries } from "@/pages/building/model/chartSeries";
import type { DealChartColors } from "@/pages/building/model/dealChartColors";
import type { YearMonth } from "@/shared/lib/dates/yearMonth";
import type { ResponsiveVariant } from "@/shared/model/responsiveVariant";

const symbolStyles = {
	sale: { symbol: "rect", symbolRotate: 45 },
	jeonse: { symbol: "circle", symbolRotate: 0 },
};

export function toChartOption(
	series: ChartSeries[],
	range: { from: YearMonth; to: YearMonth },
	colors: DealChartColors,
	layout: ResponsiveVariant,
): EChartsCoreOption {
	const style = dealChartStyles[layout].chart;
	const toValue = ({ deal }: ChartDeal) => [
		toYearMonthTimestamp(deal.month),
		deal.amount,
	];
	const toPointStyle = (chartDeal: ChartDeal) => {
		const color = colors[chartDeal.dealType];
		const markerKind = toChartMarkerKind(chartDeal.deal);

		if (markerKind === "renewal") {
			return {
				color: colors.layer,
				borderColor: color,
				borderWidth: style.renewalBorderWidth,
			};
		}

		if (markerKind === "cancelled") {
			return {
				color: colors.layer,
				borderColor: color,
				borderWidth: style.cancelledBorderWidth,
				borderType: "dotted",
			};
		}

		return { color, borderWidth: 0 };
	};

	return {
		animation: false,
		grid: {
			top: style.gridTop,
			left: style.gridLeft,
			right: style.gridRight,
			bottom: style.gridBottom,
			outerBoundsMode: "same",
			outerBoundsContain: "axisLabel",
		},
		tooltip: {
			trigger: "item",
			confine: true,
			backgroundColor: colors.layer,
			borderColor: colors.grid,
			textStyle: { color: colors.text, fontSize: style.labelFontSize },
			formatter: (params: unknown) =>
				(params as { data: { tooltipLines: string[] } }).data.tooltipLines.join(
					"<br/>",
				),
		},
		xAxis: {
			type: "time",
			min: toYearMonthTimestamp(range.from),
			max: toYearMonthTimestamp({
				year: range.to.year + Math.floor(range.to.month / 12),
				month: (range.to.month % 12) + 1,
			}),
			axisLine: { lineStyle: { color: colors.grid } },
			axisLabel: { color: colors.label, fontSize: style.labelFontSize },
			splitLine: { show: false },
		},
		yAxis: {
			type: "value",
			scale: true,
			axisLabel: {
				color: colors.label,
				fontSize: style.labelFontSize,
				formatter: (value: number) => formatAmount(value),
			},
			splitLine: { lineStyle: { color: colors.grid, type: "dashed" } },
		},
		dataZoom: [
			{
				type: "inside",
				xAxisIndex: 0,
				zoomOnMouseWheel: false,
				moveOnMouseWheel: false,
				moveOnMouseMove: true,
				preventDefaultMouseMove: false,
			},
			{
				type: "slider",
				xAxisIndex: 0,
				height: style.sliderHeight,
				bottom: style.sliderBottom,
				backgroundColor: colors.layer,
				borderColor: colors.grid,
				fillerColor: colors.grid,
				handleStyle: { color: colors.label, borderColor: colors.label },
				moveHandleStyle: { color: colors.label },
				textStyle: { color: colors.label, fontSize: style.labelFontSize },
				dataBackground: {
					lineStyle: { color: colors.grid },
					areaStyle: { color: colors.grid },
				},
			},
		],
		series: series.flatMap(({ dealType, line, points }) => [
			{
				type: "line",
				silent: true,
				showSymbol: false,
				data: line.map(toValue),
				lineStyle: { color: colors[dealType], width: style.lineWidth },
				z: 1,
			},
			{
				type: "scatter",
				...symbolStyles[dealType],
				symbolSize: style.symbolSize,
				data: points.map((chartDeal) => ({
					value: toValue(chartDeal),
					itemStyle: toPointStyle(chartDeal),
					tooltipLines: toChartTooltip(chartDeal),
				})),
				z: 2,
			},
		]),
	};
}
