"use client";

import {
	useCallback,
	useEffect,
	useLayoutEffect,
	useRef,
	useState,
} from "react";
import { fetchNearbyDealsResult } from "@/entities/building/api/fetchNearbyDealsResult";
import type { NearbyDealsCondition } from "@/entities/building/model/nearbyDealsCondition";
import type { NearbyDealsLookupResult } from "@/entities/building/model/nearbyDealsLookupResult";
import { toNearbyFilterHref } from "@/features/filterNearbyDeals/lib/toNearbyFilterHref";
import { isBuildingPath } from "@/pages/building/lib/isBuildingPath";
import { isSameCondition } from "@/pages/building/lib/isSameCondition";
import { readUrlCondition } from "@/pages/building/lib/readUrlCondition";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

interface UseNearbyDealsInPlaceOptions {
	buildingId: string;
	initialCondition: NearbyDealsCondition;
	initialResult: NearbyDealsLookupResult;
}

interface NearbyView {
	condition: NearbyDealsCondition;
	result: NearbyDealsLookupResult;
	resultCondition: NearbyDealsCondition;
	inPlace: boolean;
	restoring: boolean;
}

/**
 * 건물 상세 > 주변 거래 제자리 조회 상태
 *
 * - 서버가 렌더링한 조건과 결과에서 시작하고 제자리 조회가 일어나기 전에는 서버가 새로 준 조건과 결과를 그대로 반환
 * - resultCondition은 현재 결과를 조회한 조건이며 응답이 반영될 때만 바뀜
 * - change는 주소를 바꾸고 BFF 첫 페이지를 조회해 주변 거래 영역을 바꿈. 스크롤 위치는 유지
 * - 새 주소가 현재 주소와 같으면 기록 항목을 추가하지 않고 현재 항목을 교체
 * - 요청마다 이전 요청을 중단하고 마지막 요청의 응답만 반영
 * - 뒤로 가기와 앞으로 가기는 그 주소의 조건으로 다시 조회
 * - 마운트할 때 주소의 조건이 서버가 준 조건과 다르면 첫 화면을 그리기 전에 다시 조회하고, 응답이 반영될 때까지 restoring이 true
 * - retry는 제자리 조회가 한 번이라도 일어난 뒤에만 제공하며 같은 조건으로 다시 요청
 *
 * @param initialCondition 서버가 조회한 조건
 * @param initialResult 서버가 조회한 결과
 */
export function useNearbyDealsInPlace({
	buildingId,
	initialCondition,
	initialResult,
}: UseNearbyDealsInPlaceOptions) {
	const [view, setView] = useState<NearbyView>({
		condition: initialCondition,
		result: initialResult,
		resultCondition: initialCondition,
		inPlace: false,
		restoring: false,
	});
	const viewRef = useRef(view);
	viewRef.current = view;
	const controllerRef = useRef<Nullable<AbortController>>(null);

	const load = useCallback(
		async (condition: NearbyDealsCondition, restoring = false) => {
			controllerRef.current?.abort();

			const controller = new AbortController();
			controllerRef.current = controller;

			setView((previous) => ({
				...previous,
				condition,
				inPlace: true,
				restoring: previous.restoring || restoring,
			}));

			try {
				const result = await fetchNearbyDealsResult(
					buildingId,
					condition,
					controller.signal,
				);

				if (controllerRef.current !== controller) {
					return;
				}

				setView({
					condition,
					result,
					resultCondition: condition,
					inPlace: true,
					restoring: false,
				});
			} catch {
				return;
			}
		},
		[buildingId],
	);

	const change = useCallback(
		(patch: Partial<NearbyDealsCondition>) => {
			const current = viewRef.current.condition;
			const href = toNearbyFilterHref(
				buildingId,
				current,
				patch,
				new URLSearchParams(window.location.search),
			);
			const currentHref = `${window.location.pathname}${window.location.search}`;

			if (href === currentHref) {
				window.history.replaceState(null, "", href);
			} else {
				window.history.pushState(null, "", href);
			}

			void load({ ...current, ...patch });
		},
		[buildingId, load],
	);

	const retry = useCallback(() => {
		void load(viewRef.current.condition);
	}, [load]);

	let availableRetry: (() => void) | undefined;

	if (view.inPlace) {
		availableRetry = retry;
	}

	useLayoutEffect(() => {
		const urlCondition = readUrlCondition();

		if (!isSameCondition(urlCondition, initialCondition)) {
			void load(urlCondition, true);
		}

		return () => {
			controllerRef.current?.abort();
		};
	}, [initialCondition, load]);

	useEffect(() => {
		const handlePopState = () => {
			if (!isBuildingPath(buildingId)) {
				return;
			}

			void load(readUrlCondition());
		};

		window.addEventListener("popstate", handlePopState);

		return () => {
			window.removeEventListener("popstate", handlePopState);
		};
	}, [buildingId, load]);

	if (!view.inPlace) {
		return {
			condition: initialCondition,
			result: initialResult,
			resultCondition: initialCondition,
			restoring: false,
			change,
			retry: availableRetry,
		};
	}

	return {
		condition: view.condition,
		result: view.result,
		resultCondition: view.resultCondition,
		restoring: view.restoring,
		change,
		retry: availableRetry,
	};
}
