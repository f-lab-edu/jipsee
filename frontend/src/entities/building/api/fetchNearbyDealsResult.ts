import type { NearbyDealsCondition } from "@/entities/building/model/nearbyDealsCondition";
import type { NearbyDealsLookupResult } from "@/entities/building/model/nearbyDealsLookupResult";
import type { NearbyDealsResult } from "@/entities/building/model/nearbyDealsResult";
import { paths } from "@/shared/routes/paths";

/**
 * 건물 > 주변 거래 조회 결과
 *
 * - 브라우저에서 BFF를 호출해 조건의 첫 페이지를 조회하고 응답 상태를 결과 종류로 바꿈
 * - 200이면 found, 429이면 tooManyRequests
 * - 그 밖의 응답과 연결 실패는 failed
 * - 요청이 중단되면 AbortError를 그대로 던짐
 *
 * @param signal 요청 중단 신호
 */
export async function fetchNearbyDealsResult(
	buildingId: string,
	condition: NearbyDealsCondition,
	signal: AbortSignal,
): Promise<NearbyDealsLookupResult> {
	const query = new URLSearchParams({
		period: String(condition.period),
		type: condition.type,
		page: "0",
	});

	try {
		const response = await fetch(
			`${paths.buildingNearbyDealsApi(buildingId)}?${query}`,
			{ signal },
		);

		if (response.status === 429) {
			return { kind: "tooManyRequests" };
		}

		if (!response.ok) {
			return { kind: "failed" };
		}

		return {
			kind: "found",
			...((await response.json()) as NearbyDealsResult),
		};
	} catch (error) {
		if (signal.aborted) {
			throw error;
		}

		return { kind: "failed" };
	}
}
