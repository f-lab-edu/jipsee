import type { NearbyDeal } from "@/entities/building/model/nearbyDeal";
import type { LoadMoreStatus } from "@/features/loadMoreBuildings/model/loadMoreStatus";

export type LoadMoreNearbyDealsState = {
	deals: NearbyDeal[];
	hasNext: boolean;
	// 다음에 요청할 0부터 시작하는 페이지 번호
	nextPage: number;
	status: LoadMoreStatus;
};
