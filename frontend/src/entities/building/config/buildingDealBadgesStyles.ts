import type { HStackProps } from "@seed-design/react";
import type { BuildingDeal } from "@/entities/building/model/buildingDeal";

export interface BuildingDealBadgesStyle {
	container: HStackProps;
	tones: Record<BuildingDeal["type"], "brand" | "warning" | "positive">;
}

export const buildingDealBadgesStyles: BuildingDealBadgesStyle = {
	container: { gap: "x1" },
	tones: { jeonse: "brand", sale: "warning", wolse: "positive" },
};
