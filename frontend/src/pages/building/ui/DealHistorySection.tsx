import { Text, VStack } from "@seed-design/react";
import type { BuildingDetail } from "@/entities/building/model/buildingDetail";
import { dealHistoryCopy } from "@/pages/building/config/dealHistoryCopy";
import { dealHistorySectionStyles } from "@/pages/building/config/dealHistorySectionStyles";
import DealHistoryContent from "@/pages/building/ui/DealHistoryContent";
import type { ResponsiveVariant } from "@/shared/model/responsiveVariant";

interface DealHistorySectionProps {
	layout: ResponsiveVariant;
	detail: BuildingDetail;
}

export default function DealHistorySection({
	layout,
	detail,
}: DealHistorySectionProps) {
	const style = dealHistorySectionStyles[layout];
	const titleId = `deal-history-title-${layout}`;

	return (
		<VStack
			as="section"
			aria-labelledby={titleId}
			data-area={`deal-history-${layout}`}
			{...style.section}
		>
			<Text as="h2" id={titleId} {...style.title}>
				{dealHistoryCopy.title}
			</Text>
			{detail.deals.length > 0 && (
				<DealHistoryContent layout={layout} deals={detail.deals} />
			)}
		</VStack>
	);
}
