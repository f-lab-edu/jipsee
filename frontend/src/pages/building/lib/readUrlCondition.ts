import type { NearbyDealsCondition } from "@/entities/building/model/nearbyDealsCondition";
import { toNearbyCondition } from "@/pages/building/lib/toNearbyCondition";

/**
 * 건물 상세 > 현재 주소의 주변 거래 조건 읽기
 *
 * - 브라우저 주소의 쿼리를 조건으로 변환해 반환
 */
export function readUrlCondition(): NearbyDealsCondition {
	return toNearbyCondition(
		Object.fromEntries(new URLSearchParams(window.location.search)),
	);
}
