import type { HStackProps, VStackProps } from "@seed-design/react";
import { defineResponsiveStyles } from "@/shared/lib/defineResponsiveStyles";

export interface DealHistoryFilterStyle {
	panel: VStackProps;
	periodContent: VStackProps;
	chipContent: HStackProps;
	periodGroup: HStackProps;
	amountGroup: HStackProps;
	resetRow: HStackProps;
}

const shared: DealHistoryFilterStyle = {
	panel: { gap: "x4", py: "x3" },
	periodContent: { gap: "x2" },
	chipContent: { gap: "x2", flexWrap: "wrap" },
	periodGroup: { gap: "x2", alignItems: "center" },
	amountGroup: { gap: "x2", alignItems: "center" },
	resetRow: { justifyContent: "flex-end" },
};

export const dealHistoryFilterStyles =
	defineResponsiveStyles<DealHistoryFilterStyle>({
		mobile: shared,
		desktop: shared,
	});
