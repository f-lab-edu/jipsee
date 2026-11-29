import { fetchNearbyDeals } from "@/entities/building/api/fetchNearbyDeals";
import { nearbyDealsMock } from "@/entities/building/api/nearbyDealsMock";
import type { NearbyDealsCondition } from "@/entities/building/model/nearbyDealsCondition";
import type { NearbyDealsResult } from "@/entities/building/model/nearbyDealsResult";
import { hasApiUrl } from "@/shared/api/hasApiUrl";

const PAGE_SIZE = 20;

/**
 * 건물 > 주변 전월세 거래 한 페이지 조회
 *
 * - API_URL이 있으면 백엔드를 조회하고 응답 오류와 호출 실패는 오류 발생
 * - API_URL이 없으면 목업이 조회를 대신함
 * - 목업은 조건의 유형에 맞는 거래 중 page번째 20건과 다음 페이지 유무, 전체 건수 반환
 * - 목업에 없는 건물이면 거래 없음 반환
 * - 기간은 목업이 사용하지 않음
 *
 * @param page 0부터 시작하는 페이지 번호
 */
export async function getNearbyDealsPage(
	buildingId: string,
	condition: NearbyDealsCondition,
	page: number,
): Promise<NearbyDealsResult> {
	if (hasApiUrl()) {
		return fetchNearbyDeals(buildingId, condition, page);
	}

	const deals = nearbyDealsMock[buildingId]?.[condition.type] ?? [];
	const start = page * PAGE_SIZE;

	return {
		deals: deals.slice(start, start + PAGE_SIZE),
		hasNext: deals.length > start + PAGE_SIZE,
		totalCount: deals.length,
	};
}
