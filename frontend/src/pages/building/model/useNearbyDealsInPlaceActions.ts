import { useContext } from "react";
import {
	type NearbyDealsInPlaceActions,
	NearbyDealsInPlaceContext,
} from "@/pages/building/model/nearbyDealsInPlaceContext";

/**
 * 건물 상세 > 주변 거래 제자리 조회 동작 조회
 *
 * - 제자리 조회 컨테이너가 채운 조건 변경과 다시 시도 함수 반환
 */
export function useNearbyDealsInPlaceActions(): NearbyDealsInPlaceActions {
	return useContext(NearbyDealsInPlaceContext);
}
