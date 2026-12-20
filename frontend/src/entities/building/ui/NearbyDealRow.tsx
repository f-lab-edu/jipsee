import { Box, Grid, Text } from "@seed-design/react";
import { buildingDealCopy } from "@/entities/building/config/buildingDealCopy";
import { nearbyDealRowStyles } from "@/entities/building/config/nearbyDealRowStyles";
import { formatDealAmount } from "@/entities/building/lib/formatDealAmount";
import type { NearbyDeal } from "@/entities/building/model/nearbyDeal";
import NearbyDealBuildingName from "@/entities/building/ui/NearbyDealBuildingName";
import NearbyDealContractChip from "@/entities/building/ui/NearbyDealContractChip";
import { formatYearMonth } from "@/shared/lib/dates/formatYearMonth";

interface NearbyDealRowProps {
	deal: NearbyDeal;
	columns: string;
	currentBuildingId: string;
}

export default function NearbyDealRow({
	deal,
	columns,
	currentBuildingId,
}: NearbyDealRowProps) {
	const style = nearbyDealRowStyles;

	return (
		<Grid role="row" columns={columns} {...style.row}>
			<Box role="cell" {...style.cell}>
				<NearbyDealBuildingName
					deal={deal}
					currentBuildingId={currentBuildingId}
				/>
			</Box>
			<Box role="cell" {...style.cell}>
				<NearbyDealContractChip contract={deal.contract} dealType={deal.type} />
			</Box>
			<Box role="cell" {...style.cell}>
				<Text {...style.date}>{formatYearMonth(deal.month)}</Text>
			</Box>
			<Box role="cell" {...style.cell}>
				<Text {...style.area}>
					{`${deal.exclusiveArea}${buildingDealCopy.areaUnit}`}
				</Text>
			</Box>
			<Box role="cell" {...style.amountCell}>
				<Text {...style.amount}>
					{formatDealAmount(deal.type, deal.amount, deal.monthlyRent)}
				</Text>
			</Box>
		</Grid>
	);
}
