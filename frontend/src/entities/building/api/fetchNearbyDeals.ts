import type { NearbyDealsResponse } from "@/entities/building/api/nearbyDealsResponse";
import type { NearbyDealsCondition } from "@/entities/building/model/nearbyDealsCondition";
import type { NearbyDealsResult } from "@/entities/building/model/nearbyDealsResult";
import type { ApiResponse } from "@/shared/api/apiResponse";
import { getFromBackend } from "@/shared/api/getFromBackend";

/**
 * 건물 > 백엔드 주변 전월세 거래 조회
 *
 * - 기간, 유형, 페이지를 쿼리로 보내 호출하고 페이지 크기는 서버가 정함
 * - 2xx이면 data 필드 반환
 * - 2xx가 아닌 응답과 호출 실패는 오류 발생
 *
 * @param page 0부터 시작하는 페이지 번호
 */
export async function fetchNearbyDeals(
	buildingId: string,
	condition: NearbyDealsCondition,
	page: number,
): Promise<NearbyDealsResult> {
	const query = new URLSearchParams({
		period: String(condition.period),
		type: condition.type,
		page: String(page),
	});
	const response = await getFromBackend(
		`/buildings/${encodeURIComponent(buildingId)}/nearby-deals?${query}`,
	);

	if (!response.ok) {
		throw new Error(`주변 거래 조회 실패: ${response.status}`);
	}

	const body: ApiResponse<NearbyDealsResponse> = await response.json();

	return body.data;
}
