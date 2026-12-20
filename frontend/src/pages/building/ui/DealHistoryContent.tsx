"use client";

import {
	CalloutContent,
	CalloutDescription,
	CalloutRoot,
} from "@seed-design/react";
import { useMemo } from "react";
import type { BuildingDeal } from "@/entities/building/model/buildingDeal";
import { filterBuildingDeals } from "@/features/filterDealHistory/lib/filterBuildingDeals";
import { toDealHistoryFilterOptions } from "@/features/filterDealHistory/lib/toDealHistoryFilterOptions";
import { useDealHistoryFilter } from "@/features/filterDealHistory/model/useDealHistoryFilter";
import DealHistoryFilterToggle from "@/features/filterDealHistory/ui/DealHistoryFilterToggle";
import { dealHistoryCopy } from "@/pages/building/config/dealHistoryCopy";
import BuildingDealList from "@/pages/building/ui/BuildingDealList";
import DealChart from "@/pages/building/ui/DealChart";
import type { ResponsiveVariant } from "@/shared/model/responsiveVariant";

interface DealHistoryContentProps {
	layout: ResponsiveVariant;
	deals: BuildingDeal[];
}

export default function DealHistoryContent({
	layout,
	deals,
}: DealHistoryContentProps) {
	const { filter, defaults, zoomResetKey, change, reset } =
		useDealHistoryFilter(deals);
	const options = useMemo(() => toDealHistoryFilterOptions(deals), [deals]);
	const filteredDeals = useMemo(
		() => filterBuildingDeals(deals, filter),
		[deals, filter],
	);

	return (
		<>
			<DealHistoryFilterToggle
				layout={layout}
				filter={filter}
				defaults={defaults}
				years={options.years}
				areas={options.areas}
				onChange={change}
				onReset={reset}
			/>
			{filteredDeals.length === 0 && (
				<CalloutRoot tone="neutral">
					<CalloutContent>
						<CalloutDescription>
							{dealHistoryCopy.noFilteredDeals}
						</CalloutDescription>
					</CalloutContent>
				</CalloutRoot>
			)}
			{filteredDeals.length > 0 && (
				<DealChart
					layout={layout}
					deals={filteredDeals}
					from={filter.from}
					to={filter.to}
					zoomResetKey={zoomResetKey}
				/>
			)}
			{filteredDeals.length > 0 && (
				<BuildingDealList
					layout={layout}
					area={`deal-list-${layout}`}
					deals={filteredDeals}
					label={dealHistoryCopy.currentDealsLabel}
					showsHeader={true}
					showsStatusBadges={true}
				/>
			)}
		</>
	);
}
