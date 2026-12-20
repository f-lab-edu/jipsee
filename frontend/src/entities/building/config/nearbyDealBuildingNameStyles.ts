import type { TextProps, VStackProps } from "@seed-design/react";
import { buildingTableRowStyles } from "@/entities/building/config/buildingTableRowStyles";
import { typography } from "@/shared/config/typography";

export interface NearbyDealBuildingNameStyle {
	link: VStackProps;
	name: TextProps;
}

export const nearbyDealBuildingNameStyles: NearbyDealBuildingNameStyle = {
	link: { ...buildingTableRowStyles.link, minWidth: "0px" },
	name: {
		...typography.size15,
		fontWeight: "bold",
		color: "fg.neutral",
		maxLines: 1,
	},
};
