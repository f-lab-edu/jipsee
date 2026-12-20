"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { fetchNearbyDealsResult } from "@/entities/building/api/fetchNearbyDealsResult";
import type { NearbyDealsCondition } from "@/entities/building/model/nearbyDealsCondition";
import type { NearbyDealsLookupResult } from "@/entities/building/model/nearbyDealsLookupResult";
import { toNearbyFilterHref } from "@/features/filterNearbyDeals/lib/toNearbyFilterHref";
import { toNearbyCondition } from "@/pages/building/lib/toNearbyCondition";
import { paths } from "@/shared/routes/paths";

interface UseNearbyDealsInPlaceOptions {
	buildingId: string;
	initialCondition: NearbyDealsCondition;
	initialResult: NearbyDealsLookupResult;
}

interface NearbyView {
	condition: NearbyDealsCondition;
	result: NearbyDealsLookupResult;
	inPlace: boolean;
}

function readUrlCondition(): NearbyDealsCondition {
	return toNearbyCondition(
		Object.fromEntries(new URLSearchParams(window.location.search)),
	);
}

function isSameCondition(a: NearbyDealsCondition, b: NearbyDealsCondition) {
	return a.period === b.period && a.type === b.type;
}

function isBuildingPath(buildingId: string): boolean {
	return (
		decodeURIComponent(window.location.pathname) ===
		decodeURIComponent(paths.building(buildingId))
	);
}

/**
 * 건물 상세 > 주변 거래 제자리 조회 상태
 *
 * - 서버가 렌더링한 조건과 결과에서 시작
 * - change는 주소를 바꾸고 BFF 첫 페이지를 조회해 주변 거래 영역을 바꿈. 스크롤 위치는 유지
 * - 새 주소가 현재 주소와 같으면 기록 항목을 추가하지 않고 현재 항목을 교체
 * - 요청마다 이전 요청을 중단하고 마지막 요청의 응답만 반영
 * - 뒤로 가기와 앞으로 가기는 그 주소의 조건으로 다시 조회
 * - 마운트할 때 주소의 조건이 서버가 준 조건과 다르면 다시 조회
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
		inPlace: false,
	});
	const viewRef = useRef(view);
	viewRef.current = view;
	const controllerRef = useRef<AbortController | null>(null);

	const load = useCallback(
		async (condition: NearbyDealsCondition) => {
			controllerRef.current?.abort();

			const controller = new AbortController();
			controllerRef.current = controller;

			setView((previous) => ({ ...previous, condition, inPlace: true }));

			try {
				const result = await fetchNearbyDealsResult(
					buildingId,
					condition,
					controller.signal,
				);

				if (controllerRef.current !== controller) {
					return;
				}

				setView({ condition, result, inPlace: true });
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

	useEffect(() => {
		const urlCondition = readUrlCondition();

		if (!isSameCondition(urlCondition, initialCondition)) {
			void load(urlCondition);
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

	return {
		condition: view.condition,
		result: view.result,
		change,
		retry: view.inPlace ? retry : undefined,
	};
}
