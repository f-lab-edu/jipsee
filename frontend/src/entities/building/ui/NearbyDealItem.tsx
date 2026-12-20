import { Box, HStack, Text, VStack } from "@seed-design/react";
import { buildingDealCopy } from "@/entities/building/config/buildingDealCopy";
import { nearbyDealItemStyles } from "@/entities/building/config/nearbyDealItemStyles";
import { formatDealAmount } from "@/entities/building/lib/formatDealAmount";
import type { NearbyDeal } from "@/entities/building/model/nearbyDeal";
import NearbyDealBuildingName from "@/entities/building/ui/NearbyDealBuildingName";
import NearbyDealContractChip from "@/entities/building/ui/NearbyDealContractChip";
import { formatYearMonth } from "@/shared/lib/dates/formatYearMonth";

interface NearbyDealItemProps {
	deal: NearbyDeal;
	currentBuildingId: string;
}

export default function NearbyDealItem({
	deal,
	currentBuildingId,
}: NearbyDealItemProps) {
	const style = nearbyDealItemStyles;

	return (
		<HStack {...style.item}>
			<VStack {...style.body}>
				<NearbyDealBuildingName
					deal={deal}
					currentBuildingId={currentBuildingId}
				/>
				<HStack {...style.meta}>
					<NearbyDealContractChip
						contract={deal.contract}
						dealType={deal.type}
					/>
					<Text {...style.metaText}>{formatYearMonth(deal.month)}</Text>
					<Text {...style.metaText}>
						{`${deal.exclusiveArea}${buildingDealCopy.areaUnit}`}
					</Text>
				</HStack>
			</VStack>
			<Box {...style.amountBox}>
				<Text {...style.amount}>
					{formatDealAmount(deal.type, deal.amount, deal.monthlyRent)}
				</Text>
			</Box>
		</HStack>
	);
}
