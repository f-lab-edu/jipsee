import { getNearbyDealsPage } from "@/entities/building/api/getNearbyDealsPage";
import type { NearbyDealsCondition } from "@/entities/building/model/nearbyDealsCondition";
import type { NearbyDealsLookupResult } from "@/entities/building/model/nearbyDealsLookupResult";

/**
 * 건물 > 같은 법정동 주변 전월세 거래 조회
 *
 * - 한 페이지 조회가 성공하면 found와 그 페이지 반환
 * - 429를 포함한 조회 실패는 failed 반환. 주변 거래 영역만 오류로 바꾸고 건물 상세 화면은 유지하기 때문
 *
 * @param page 0부터 시작하는 페이지 번호
 */
export async function getNearbyDeals(
	buildingId: string,
	condition: NearbyDealsCondition,
	page = 0,
): Promise<NearbyDealsLookupResult> {
	try {
		return {
			kind: "found",
			...(await getNearbyDealsPage(buildingId, condition, page)),
		};
	} catch {
		return { kind: "failed" };
	}
}
