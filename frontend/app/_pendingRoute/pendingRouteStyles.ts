import type { BoxProps } from "@seed-design/react";

export const pendingRouteStyles: { overlay: BoxProps } = {
	overlay: {
		position: "fixed",
		top: 0,
		right: 0,
		bottom: 0,
		left: 0,
		zIndex: 2,
		overflowY: "auto",
		bg: "var(--jipsee-color-bg-page)",
	},
};
