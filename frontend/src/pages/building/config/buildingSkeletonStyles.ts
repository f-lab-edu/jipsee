import type { BoxProps, VStackProps } from "@seed-design/react";

export const buildingSkeletonStyles: { main: VStackProps; body: BoxProps } = {
	main: { flexGrow: 1 },
	body: { px: { base: "spacingX.globalGutter", lg: 0 }, pt: "x5" },
};
