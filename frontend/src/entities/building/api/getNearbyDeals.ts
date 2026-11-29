import { getNearbyDealsPage } from "@/entities/building/api/getNearbyDealsPage";
import type { NearbyDealsCondition } from "@/entities/building/model/nearbyDealsCondition";
import type { NearbyDealsResult } from "@/entities/building/model/nearbyDealsResult";

const EMPTY_RESULT: NearbyDealsResult = {
	deals: [],
	hasNext: false,
	totalCount: 0,
};

/**
 * 건물 > 같은 법정동 주변 전월세 거래 조회
 *
 * - 한 페이지 조회가 성공하면 그대로 반환
 * - 조회가 실패하면 거래 없음 반환해 건물 상세 화면은 그대로 보여 줌
 *
 * @param page 0부터 시작하는 페이지 번호
 */
export async function getNearbyDeals(
	buildingId: string,
	condition: NearbyDealsCondition,
	page = 0,
): Promise<NearbyDealsResult> {
	try {
		return await getNearbyDealsPage(buildingId, condition, page);
	} catch {
		return EMPTY_RESULT;
	}
}
