import type { BoxProps, VStackProps } from "@seed-design/react";

export const buildingSkeletonStyles: { main: VStackProps; body: BoxProps } = {
	main: { flexGrow: 1 },
	body: { px: "spacingX.globalGutter", pt: "x5" },
};
