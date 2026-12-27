import { useContext } from "react";
import {
	type PendingNavigate,
	PendingRouteContext,
} from "@/shared/lib/pendingRoute/pendingRouteContext";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

/**
 * 화면 전환 > 이동 함수 조회
 *
 * - 대기 화면 영역 밖에서는 null 반환
 */
export function usePendingRoute(): Nullable<PendingNavigate> {
	return useContext(PendingRouteContext);
}
