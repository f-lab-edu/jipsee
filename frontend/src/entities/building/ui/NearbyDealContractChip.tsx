import { BadgeLabel, BadgeRoot } from "@seed-design/react";
import { buildingDealCopy } from "@/entities/building/config/buildingDealCopy";
import type { NearbyDeal } from "@/entities/building/model/nearbyDeal";

interface NearbyDealContractChipProps {
	contract: NearbyDeal["contract"];
	dealType: NearbyDeal["type"];
}

export default function NearbyDealContractChip({
	contract,
	dealType,
}: NearbyDealContractChipProps) {
	if (contract === null) {
		return null;
	}

	return (
		<BadgeRoot
			variant="weak"
			size="medium"
			tone={dealType === "jeonse" ? "brand" : "positive"}
		>
			<BadgeLabel>{buildingDealCopy.contractLabels[contract]}</BadgeLabel>
		</BadgeRoot>
	);
}
