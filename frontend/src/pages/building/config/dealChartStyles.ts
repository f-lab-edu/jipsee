import type {
	BoxProps,
	FlexProps,
	HStackProps,
	TextProps,
	VStackProps,
} from "@seed-design/react";
import type { CSSProperties, SVGProps } from "react";
import { typography } from "@/shared/config/typography";
import { defineResponsiveStyles } from "@/shared/lib/defineResponsiveStyles";

export interface DealChartOptionStyle {
	labelFontSize: number;
	symbolSize: number;
	lineWidth: number;
	renewalBorderWidth: number;
	cancelledBorderWidth: number;
	sliderHeight: number;
	sliderBottom: number;
	gridTop: number;
	gridLeft: number;
	gridRight: number;
	gridBottom: number;
}

export interface DealChartStyle {
	root: VStackProps;
	legend: FlexProps;
	legendItem: HStackProps;
	legendLabel: TextProps;
	legendMarkerDiameter: number;
	graph: BoxProps;
	chart: DealChartOptionStyle;
	markerSvg: SVGProps<SVGSVGElement>;
	markerColors: {
		jeonse: CSSProperties;
		sale: CSSProperties;
		neutralMuted: CSSProperties;
	};
}

const shared: Pick<
	DealChartStyle,
	"markerColors" | "markerSvg" | "legend" | "legendItem" | "legendLabel"
> = {
	markerColors: {
		jeonse: { color: "var(--seed-color-bg-brand-solid)" },
		sale: { color: "var(--seed-color-fg-warning)" },
		neutralMuted: { color: "var(--seed-color-fg-neutral-muted)" },
	},
	markerSvg: { overflow: "visible" },
	legend: { wrap: "wrap", alignItems: "center", gap: "8px 14px" },
	legendItem: { alignItems: "center", gap: "x1_5" },
	legendLabel: { ...typography.size13, color: "fg.neutralMuted" },
};

const sharedChart: Pick<
	DealChartOptionStyle,
	| "lineWidth"
	| "renewalBorderWidth"
	| "cancelledBorderWidth"
	| "sliderHeight"
	| "sliderBottom"
> = {
	lineWidth: 1.5,
	renewalBorderWidth: 3,
	cancelledBorderWidth: 2,
	sliderHeight: 20,
	sliderBottom: 4,
};

export const dealChartStyles = defineResponsiveStyles<DealChartStyle>({
	mobile: {
		...shared,
		root: { gap: "x3" },
		legendMarkerDiameter: 10,
		graph: { width: "100%", height: "224px", style: { touchAction: "pan-y" } },
		chart: {
			...sharedChart,
			labelFontSize: 11,
			symbolSize: 12,
			gridTop: 12,
			gridLeft: 4,
			gridRight: 12,
			gridBottom: 52,
		},
	},
	desktop: {
		...shared,
		root: { gap: "x3_5" },
		legendMarkerDiameter: 12,
		graph: { width: "100%", height: "284px", style: { touchAction: "pan-y" } },
		chart: {
			...sharedChart,
			labelFontSize: 12,
			symbolSize: 14,
			gridTop: 12,
			gridLeft: 4,
			gridRight: 16,
			gridBottom: 56,
		},
	},
});
