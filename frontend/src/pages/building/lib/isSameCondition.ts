import type { NearbyDealsCondition } from "@/entities/building/model/nearbyDealsCondition";

/**
 * 건물 상세 > 주변 거래 조건 동일 여부
 *
 * - 기간과 유형이 모두 같으면 true 반환
 */
export function isSameCondition(
	first: NearbyDealsCondition,
	second: NearbyDealsCondition,
): boolean {
	return first.period === second.period && first.type === second.type;
}
