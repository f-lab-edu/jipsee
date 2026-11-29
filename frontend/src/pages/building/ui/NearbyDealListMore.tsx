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

/**
 * 건물 상세 > 주변 거래 목록과 더 보기
 *
 * - 서버가 그린 처음 20건에 더 보기로 받은 거래를 이어 붙이기
 * - 목록 아래에 더 보기 영역 출력
 * - 기간이나 유형이 바뀌면 호출하는 쪽의 key 재생성으로 처음 20건부터 다시 시작
 *
 * @param deals 서버가 그린 처음 거래 목록
 * @param hasNext 처음 목록 뒤에 다음 페이지가 있는지 여부
 */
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
			<NearbyDealList layout={layout} deals={deals} />
			<LoadMoreArea
				variant={layout}
				hasNext={hasNext}
				status={status}
				onLoadMore={loadMore}
			/>
		</>
	);
}
