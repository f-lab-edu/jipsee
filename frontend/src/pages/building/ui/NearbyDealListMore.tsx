"use client";

import type { NearbyDeal } from "@/entities/building/model/nearbyDeal";
import type { NearbyDealsCondition } from "@/entities/building/model/nearbyDealsCondition";
import { useLoadMoreNearbyDeals } from "@/features/loadMoreBuildings/model/useLoadMoreNearbyDeals";
import LoadMoreArea from "@/features/loadMoreBuildings/ui/LoadMoreArea";
import NearbyDealList from "@/pages/building/ui/NearbyDealList";
import type { ResponsiveVariant } from "@/shared/model/responsiveVariant";

interface NearbyDealListMoreProps {
	layout: ResponsiveVariant;
	buildingId: string;
	condition: NearbyDealsCondition;
	deals: NearbyDeal[];
	hasNext: boolean;
}

export default function NearbyDealListMore({
	layout,
	buildingId,
	condition,
	deals: initialDeals,
	hasNext: initialHasNext,
}: NearbyDealListMoreProps) {
	const { deals, hasNext, status, loadMore } = useLoadMoreNearbyDeals({
		buildingId,
		condition,
		initialDeals,
		initialHasNext,
	});

	return (
		<>
			<NearbyDealList
				layout={layout}
				deals={deals}
				currentBuildingId={buildingId}
			/>
			<LoadMoreArea
				variant={layout}
				hasNext={hasNext}
				status={status}
				onLoadMore={loadMore}
			/>
		</>
	);
}
