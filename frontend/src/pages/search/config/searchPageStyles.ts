import type { BoxProps, VStackProps } from "@seed-design/react";

export interface SearchPageStyle {
	panelGroup: VStackProps;
	guideCell: BoxProps;
	skeletonCell: BoxProps;
}

export const searchPageStyles: SearchPageStyle = {
	panelGroup: { gap: { base: 0, lg: "x3" } },
	guideCell: { pt: { base: "x2_5", lg: 0 } },
	skeletonCell: {
		px: { base: "spacingX.globalGutter", lg: 0 },
		pt: { base: "x1", lg: 0 },
	},
};
