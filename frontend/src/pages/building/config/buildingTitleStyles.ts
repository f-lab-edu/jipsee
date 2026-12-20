import type {
	BoxProps,
	IconProps,
	TextProps,
	VStackProps,
} from "@seed-design/react";
import { typography } from "@/shared/config/typography";
import { toResponsiveTypography } from "@/shared/lib/responsiveTypography/toResponsiveTypography";

export interface BuildingTitleStyle {
	root: VStackProps;
	row: BoxProps;
	backButton: BoxProps;
	backIcon: Omit<IconProps, "svg">;
	titleGroup: VStackProps;
	title: TextProps;
	address: TextProps;
}

const titleTypography = toResponsiveTypography(
	typography.size18LineHeight24,
	typography.size28,
);

export const buildingTitleStyles: BuildingTitleStyle = {
	root: {
		width: { base: "auto", lg: "full" },
		maxWidth: { base: "none", lg: "1152px" },
		mx: { base: 0, lg: "auto" },
		px: { base: "spacingX.globalGutter", lg: "x6" },
		pt: { base: "x5", lg: "x7" },
		pb: { base: 0, lg: "x6" },
	},
	row: {
		display: { base: "block", lg: "flex" },
		gap: "x3",
		alignItems: "flex-start",
	},
	backButton: {
		display: { base: "none", lg: "flex" },
		alignItems: "center",
		justifyContent: "center",
		flexShrink: 0,
		width: "44px",
		height: "44px",
		borderRadius: "full",
		bg: "bg.layerDefault",
	},
	backIcon: { size: "22px", color: "fg.neutral" },
	titleGroup: { minWidth: "0px" },
	title: {
		...titleTypography,
		fontWeight: "bold",
		color: "fg.neutral",
		maxLines: 1,
	},
	address: {
		...typography.size16LineHeight24,
		color: "fg.neutralMuted",
		maxLines: 1,
	},
};
