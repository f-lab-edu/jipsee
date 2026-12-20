import type { HStackProps, TextProps, VStackProps } from "@seed-design/react";
import { typography } from "@/shared/config/typography";
import { defineResponsiveStyles } from "@/shared/lib/defineResponsiveStyles";

export interface BuildingRegisterSectionStyle {
	container: VStackProps;
	row: HStackProps;
	dongName: TextProps;
	item: TextProps;
	footer: HStackProps;
	source: TextProps;
	baseMonth: TextProps;
}

const sharedRow: HStackProps = { gap: "x3", flexWrap: "wrap" };

export const buildingRegisterSectionStyles =
	defineResponsiveStyles<BuildingRegisterSectionStyle>({
		mobile: {
			container: {
				gap: "x3",
				bg: "bg.layerDefault",
				pt: "x5",
				px: "spacingX.globalGutter",
				pb: "x6",
			},
			row: sharedRow,
			dongName: {
				...typography.size14,
				fontWeight: "bold",
				color: "fg.neutral",
			},
			item: { ...typography.size14, color: "fg.neutral" },
			footer: { justifyContent: "space-between", pt: "x1" },
			source: { ...typography.size12LineHeight16, color: "fg.neutralMuted" },
			baseMonth: {
				...typography.size12LineHeight16,
				color: "fg.neutralMuted",
			},
		},
		desktop: {
			container: {
				gap: "x3",
				bg: "bg.layerDefault",
				p: "x6",
				borderRadius: "r5",
				borderWidth: 1,
				borderColor: "stroke.neutralMuted",
			},
			row: sharedRow,
			dongName: {
				...typography.size14,
				fontWeight: "bold",
				color: "fg.neutral",
			},
			item: { ...typography.size14, color: "fg.neutral" },
			footer: { justifyContent: "space-between", pt: "x1" },
			source: { ...typography.size13, color: "fg.neutralMuted" },
			baseMonth: { ...typography.size13, color: "fg.neutralMuted" },
		},
	});
