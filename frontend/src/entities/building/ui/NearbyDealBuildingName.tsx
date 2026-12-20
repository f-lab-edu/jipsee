import { Text, VStack } from "@seed-design/react";
import Link from "next/link";
import { nearbyDealBuildingNameStyles } from "@/entities/building/config/nearbyDealBuildingNameStyles";
import type { NearbyDeal } from "@/entities/building/model/nearbyDeal";
import { paths } from "@/shared/routes/paths";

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
			<Link href={paths.building(deal.buildingId)}>
				<Text {...style.name}>{deal.buildingName}</Text>
			</Link>
		</VStack>
	);
}
