import { BadgeLabel, BadgeRoot, HStack } from "@seed-design/react";
import { buildingDealBadgesStyles } from "@/entities/building/config/buildingDealBadgesStyles";
import { buildingDealCopy } from "@/entities/building/config/buildingDealCopy";
import { toDealLabel } from "@/entities/building/lib/toDealLabel";
import type { BuildingDeal } from "@/entities/building/model/buildingDeal";

interface BuildingDealBadgesProps {
	deal: BuildingDeal;
	showsStatusBadges: boolean;
}

export default function BuildingDealBadges({
	deal,
	showsStatusBadges,
}: BuildingDealBadgesProps) {
	const style = buildingDealBadgesStyles;

	return (
		<HStack {...style.container}>
			<BadgeRoot variant="weak" size="medium" tone={style.tones[deal.type]}>
				<BadgeLabel>{toDealLabel(deal)}</BadgeLabel>
			</BadgeRoot>
			{showsStatusBadges && deal.cancelled && (
				<BadgeRoot variant="outline" size="medium" tone="critical">
					<BadgeLabel>{buildingDealCopy.cancelled}</BadgeLabel>
				</BadgeRoot>
			)}
		</HStack>
	);
}
