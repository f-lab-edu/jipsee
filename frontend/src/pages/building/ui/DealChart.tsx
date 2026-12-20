"use client";

import { VStack } from "@seed-design/react";
import type { BuildingDeal } from "@/entities/building/model/buildingDeal";
import { dealChartStyles } from "@/pages/building/config/dealChartStyles";
import { toChartDeals } from "@/pages/building/lib/toChartDeals";
import DealChartCanvas from "@/pages/building/ui/DealChartCanvas";
import DealChartLegend from "@/pages/building/ui/DealChartLegend";
import type { YearMonth } from "@/shared/lib/dates/yearMonth";
import type { ResponsiveVariant } from "@/shared/model/responsiveVariant";

interface DealChartProps {
	layout: ResponsiveVariant;
	deals: BuildingDeal[];
	from: YearMonth;
	to: YearMonth;
	zoomResetKey: string;
}

export default function DealChart({
	layout,
	deals,
	from,
	to,
	zoomResetKey,
}: DealChartProps) {
	const style = dealChartStyles[layout];
	const chartDeals = toChartDeals(deals);

	if (chartDeals.length === 0) {
		return null;
	}

	return (
		<VStack data-area={`deal-chart-${layout}`} {...style.root}>
			<DealChartLegend layout={layout} />
			<DealChartCanvas
				layout={layout}
				chartDeals={chartDeals}
				from={from}
				to={to}
				zoomResetKey={zoomResetKey}
			/>
		</VStack>
	);
}
