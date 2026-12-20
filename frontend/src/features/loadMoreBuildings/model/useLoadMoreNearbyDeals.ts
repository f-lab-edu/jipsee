"use client";

import { useCallback, useRef, useState } from "react";
import { fetchNearbyDealsPage } from "@/entities/building/api/fetchNearbyDealsPage";
import type { NearbyDeal } from "@/entities/building/model/nearbyDeal";
import type { NearbyDealsCondition } from "@/entities/building/model/nearbyDealsCondition";
import type { LoadMoreNearbyDealsState } from "@/features/loadMoreBuildings/model/loadMoreNearbyDealsState";
import { TooManyRequestsError } from "@/shared/api/tooManyRequestsError";

interface UseLoadMoreNearbyDealsOptions {
	buildingId: string;
	condition: NearbyDealsCondition;
	initialDeals: NearbyDeal[];
	initialHasNext: boolean;
}

/**
 * 더 보기 > 주변 거래 목록 상태
 *
 * - 처음 20건에서 시작해 loadMore를 부를 때마다 다음 페이지를 불러와 목록 끝에 추가
 * - 불러오는 중에는 loadMore를 다시 불러도 요청하지 않음
 * - 이미 불러온 거래와 유형, 번호가 같은 거래는 붙이지 않음
 * - 응답 상태가 429이면 같은 페이지를 그대로 두고 tooManyRequests 상태로, 그 밖의 실패는 오류 상태로 바꿈. 다시 부르면 같은 페이지를 요청
 *
 * @param condition 기간과 유형. 바뀌면 호출하는 쪽의 key 재생성 필요
 */
export function useLoadMoreNearbyDeals({
	buildingId,
	condition,
	initialDeals,
	initialHasNext,
}: UseLoadMoreNearbyDealsOptions) {
	const [state, setState] = useState<LoadMoreNearbyDealsState>({
		deals: initialDeals,
		hasNext: initialHasNext,
		nextPage: 1,
		status: "idle",
	});
	const stateRef = useRef(state);
	stateRef.current = state;

	const loadMore = useCallback(async () => {
		const current = stateRef.current;

		if (current.status === "loading" || !current.hasNext) {
			return;
		}

		setState((previous) => ({ ...previous, status: "loading" }));

		try {
			const page = await fetchNearbyDealsPage(
				buildingId,
				condition,
				current.nextPage,
			);

			setState((previous) => {
				const loadedKeys = new Set(
					previous.deals.map((deal) => `${deal.type}-${deal.id}`),
				);
				const newDeals = page.deals.filter(
					(deal) => !loadedKeys.has(`${deal.type}-${deal.id}`),
				);

				return {
					deals: [...previous.deals, ...newDeals],
					hasNext: page.hasNext,
					nextPage: previous.nextPage + 1,
					status: "idle",
				};
			});
		} catch (error) {
			if (error instanceof TooManyRequestsError) {
				setState((previous) => ({ ...previous, status: "tooManyRequests" }));

				return;
			}

			setState((previous) => ({ ...previous, status: "error" }));
		}
	}, [buildingId, condition]);

	return { ...state, loadMore };
}
