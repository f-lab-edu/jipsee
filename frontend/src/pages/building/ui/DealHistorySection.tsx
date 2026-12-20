import { Text, VStack } from "@seed-design/react";
import { toDealMonthRange } from "@/entities/building/lib/toDealMonthRange";
import type { BuildingDetail } from "@/entities/building/model/buildingDetail";
import { dealHistoryCopy } from "@/pages/building/config/dealHistoryCopy";
import { dealHistorySectionStyles } from "@/pages/building/config/dealHistorySectionStyles";
import BuildingDealList from "@/pages/building/ui/BuildingDealList";
import DealChart from "@/pages/building/ui/DealChart";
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
	const monthRange =
		detail.deals.length > 0 ? toDealMonthRange(detail.deals) : null;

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
			{monthRange !== null && (
				<DealChart
					layout={layout}
					deals={detail.deals}
					from={monthRange.from}
					to={monthRange.to}
					zoomResetKey=""
				/>
			)}
			{detail.deals.length > 0 && (
				<BuildingDealList
					layout={layout}
					area={`deal-list-${layout}`}
					deals={detail.deals}
					label={dealHistoryCopy.currentDealsLabel}
					showsHeader={true}
					showsStatusBadges={true}
				/>
			)}
		</VStack>
	);
}
