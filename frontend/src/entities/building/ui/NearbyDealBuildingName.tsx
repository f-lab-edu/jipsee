import { Text, VStack } from "@seed-design/react";
import { nearbyDealBuildingNameStyles } from "@/entities/building/config/nearbyDealBuildingNameStyles";
import type { NearbyDeal } from "@/entities/building/model/nearbyDeal";
import { paths } from "@/shared/routes/paths";
import PendingLink from "@/shared/ui/PendingLink";

interface NearbyDealBuildingNameProps {
	deal: NearbyDeal;
	currentBuildingId: string;
}

export default function NearbyDealBuildingName({
	deal,
	currentBuildingId,
}: NearbyDealBuildingNameProps) {
	const style = nearbyDealBuildingNameStyles;

	if (deal.buildingId === currentBuildingId) {
		return <Text {...style.name}>{deal.buildingName}</Text>;
	}

	return (
		<VStack asChild {...style.link}>
			<PendingLink href={paths.building(deal.buildingId)}>
				<Text {...style.name}>{deal.buildingName}</Text>
			</PendingLink>
		</VStack>
	);
}
