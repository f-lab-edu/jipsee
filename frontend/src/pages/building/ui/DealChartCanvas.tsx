"use client";

import { Box } from "@seed-design/react";
import { useEffect, useMemo, useRef, useState } from "react";
import { dealChartStyles } from "@/pages/building/config/dealChartStyles";
import { readChartColors } from "@/pages/building/lib/readChartColors";
import { toChartLabel } from "@/pages/building/lib/toChartLabel";
import { toChartOption } from "@/pages/building/lib/toChartOption";
import { toChartSeries } from "@/pages/building/lib/toChartSeries";
import type { ChartDeal } from "@/pages/building/model/chartDeal";
import type { DealChartColors } from "@/pages/building/model/dealChartColors";
import { useDealChart } from "@/pages/building/model/useDealChart";
import type { YearMonth } from "@/shared/lib/dates/yearMonth";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";
import type { ResponsiveVariant } from "@/shared/model/responsiveVariant";

interface DealChartCanvasProps {
	layout: ResponsiveVariant;
	chartDeals: ChartDeal[];
	from: YearMonth;
	to: YearMonth;
	zoomResetKey: string;
}

export default function DealChartCanvas({
	layout,
	chartDeals,
	from,
	to,
	zoomResetKey,
}: DealChartCanvasProps) {
	const container = useRef<HTMLDivElement>(null);
	const [colors, setColors] = useState<Nullable<DealChartColors>>(null);
	const option = useMemo(() => {
		if (colors === null) {
			return null;
		}

		return toChartOption(
			toChartSeries(chartDeals),
			{ from, to },
			colors,
			layout,
		);
	}, [colors, chartDeals, from, to, layout]);

	useDealChart(container, option, zoomResetKey);

	const style = dealChartStyles[layout];

	useEffect(() => {
		setColors(readChartColors());
	}, []);

	return (
		<Box
			ref={container}
			role="img"
			aria-label={toChartLabel(chartDeals)}
			{...style.graph}
		/>
	);
}
