import type { NearbyDealsCondition } from "@/entities/building/model/nearbyDealsCondition";
import type { NearbyDealsResult } from "@/entities/building/model/nearbyDealsResult";
import { TooManyRequestsError } from "@/shared/api/tooManyRequestsError";
import { paths } from "@/shared/routes/paths";

/**
 * 건물 > 주변 거래 페이지 조회
 *
 * - 브라우저에서 BFF를 호출해 조건에 맞는 page번째 페이지 반환
 * - 응답 상태가 429이면 TooManyRequestsError 발생
 * - 그 밖에 응답이 실패이거나 연결에 실패하면 오류 발생
 *
 * @param page 0부터 시작하는 페이지 번호
 */
export async function fetchNearbyDealsPage(
	buildingId: string,
	condition: NearbyDealsCondition,
	page: number,
): Promise<NearbyDealsResult> {
	const query = new URLSearchParams({
		period: String(condition.period),
		type: condition.type,
		page: String(page),
	});
	const response = await fetch(
		`${paths.buildingNearbyDealsApi(buildingId)}?${query}`,
	);

	if (response.status === 429) {
		throw new TooManyRequestsError();
	}

	if (!response.ok) {
		throw new Error(`주변 거래 페이지 조회 실패: ${response.status}`);
	}

	return (await response.json()) as NearbyDealsResult;
}
