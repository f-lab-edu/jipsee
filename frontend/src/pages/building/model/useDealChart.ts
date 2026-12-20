import { LineChart, ScatterChart } from "echarts/charts";
import {
	DataZoomInsideComponent,
	DataZoomSliderComponent,
	GridComponent,
	TooltipComponent,
} from "echarts/components";
import { type ECharts, type EChartsCoreOption, init, use } from "echarts/core";
import { CanvasRenderer } from "echarts/renderers";
import { type RefObject, useEffect, useRef } from "react";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

use([
	LineChart,
	ScatterChart,
	GridComponent,
	TooltipComponent,
	DataZoomInsideComponent,
	DataZoomSliderComponent,
	CanvasRenderer,
]);

export function useDealChart(
	container: RefObject<Nullable<HTMLDivElement>>,
	option: Nullable<EChartsCoreOption>,
	zoomResetKey: string,
): void {
	const chartRef = useRef<Nullable<ECharts>>(null);
	const optionRef = useRef<Nullable<EChartsCoreOption>>(null);
	const zoomResetKeyRef = useRef(zoomResetKey);

	useEffect(() => {
		optionRef.current = option;
		const isZoomReset = zoomResetKeyRef.current !== zoomResetKey;
		zoomResetKeyRef.current = zoomResetKey;

		if (option !== null) {
			chartRef.current?.setOption(option, {
				replaceMerge: isZoomReset ? ["series", "dataZoom"] : ["series"],
			});
		}
	}, [option, zoomResetKey]);

	useEffect(() => {
		const element = container.current;

		if (element === null) {
			return;
		}

		const observer = new ResizeObserver(([entry]) => {
			if (chartRef.current !== null) {
				chartRef.current.resize();
				return;
			}

			if (entry.contentRect.width === 0) {
				return;
			}

			const chart = init(element);
			chartRef.current = chart;

			if (optionRef.current !== null) {
				chart.setOption(optionRef.current);
			}
		});

		const releaseWheel = (event: WheelEvent) => event.stopPropagation();

		element.addEventListener("wheel", releaseWheel, {
			capture: true,
			passive: true,
		});
		observer.observe(element);

		return () => {
			element.removeEventListener("wheel", releaseWheel, { capture: true });
			observer.disconnect();
			chartRef.current?.dispose();
			chartRef.current = null;
		};
	}, [container]);
}
