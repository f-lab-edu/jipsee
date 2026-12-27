import { useContext } from "react";
import { PendingCancelContext } from "@/shared/lib/pendingRoute/pendingCancelContext";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

/**
 * 화면 전환 > 이동 취소 함수 조회
 *
 * - 대기 화면 밖에서는 null 반환
 */
export function usePendingCancel(): Nullable<() => void> {
	return useContext(PendingCancelContext);
}
