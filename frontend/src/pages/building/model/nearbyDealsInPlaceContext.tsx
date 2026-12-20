"use client";

import { createContext, useContext } from "react";
import type { NearbyDealsCondition } from "@/entities/building/model/nearbyDealsCondition";

export interface NearbyDealsInPlaceActions {
	change: (patch: Partial<NearbyDealsCondition>) => void;
	retry: (() => void) | undefined;
}

export const NearbyDealsInPlaceContext =
	createContext<NearbyDealsInPlaceActions | null>(null);

/**
 * 건물 상세 > 주변 거래 제자리 조회 동작 조회
 *
 * - 제자리 조회 컨테이너 안에서만 사용. 밖에서 부르면 오류 발생
 */
export function useNearbyDealsInPlaceActions(): NearbyDealsInPlaceActions {
	const actions = useContext(NearbyDealsInPlaceContext);

	if (actions === null) {
		throw new Error("NearbyDealsInPlaceContext 밖에서 사용할 수 없음");
	}

	return actions;
}
