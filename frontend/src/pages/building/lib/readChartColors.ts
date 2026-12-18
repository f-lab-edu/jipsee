import type { DealChartColors } from "@/pages/building/model/dealChartColors";

export function readChartColors(): DealChartColors {
	const computed = getComputedStyle(document.documentElement);
	const read = (name: string) => computed.getPropertyValue(name).trim();

	return {
		jeonse: read("--seed-color-bg-brand-solid"),
		sale: read("--seed-color-fg-warning"),
		layer: read("--seed-color-bg-layer-default"),
		grid: read("--seed-color-stroke-neutral-weak"),
		label: read("--seed-color-fg-neutral-muted"),
		text: read("--seed-color-fg-neutral"),
	};
}
