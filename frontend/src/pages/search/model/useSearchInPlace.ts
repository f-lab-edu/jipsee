"use client";

import {
	useCallback,
	useEffect,
	useLayoutEffect,
	useRef,
	useState,
} from "react";
import { fetchBuildingSearchResult } from "@/entities/building/api/fetchBuildingSearchResult";
import type { BuildingSearchResult } from "@/entities/building/model/buildingSearchResult";
import { readUrlKeyword } from "@/pages/search/lib/readUrlKeyword";
import { toKeyword } from "@/pages/search/lib/toKeyword";
import { toSearchTitle } from "@/pages/search/lib/toSearchTitle";
import { toPageTitle } from "@/shared/lib/metadata/toPageTitle";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";
import { paths } from "@/shared/routes/paths";

interface UseSearchInPlaceOptions {
	initialKeyword: string;
	initialResult: BuildingSearchResult;
}

interface SearchView {
	keyword: string;
	result: BuildingSearchResult;
	resultKeyword: string;
	inPlace: boolean;
	restoring: boolean;
}

/**
 * 검색 > 제자리 조회 상태
 *
 * - 서버가 렌더링한 검색어와 결과에서 시작하고 제자리 조회가 일어나기 전에는 서버가 새로 준 검색어와 결과를 그대로 반환
 * - submit은 주소와 제목을 바꾸고 BFF 첫 페이지를 조회해 결과 영역을 바꿈. 새 검색은 스크롤을 맨 위로 이동
 * - 새 주소가 현재 주소의 검색어와 같으면 기록 항목을 추가하지 않고 현재 항목을 교체
 * - 요청마다 이전 요청을 중단하고 마지막 요청의 응답만 반영
 * - 뒤로 가기와 앞으로 가기는 그 주소의 검색어로 다시 조회
 * - 마운트할 때 주소의 검색어가 서버가 준 검색어와 다르면 첫 화면을 그리기 전에 다시 조회하고, 응답이 반영될 때까지 restoring이 true
 * - retry는 제자리 조회가 한 번이라도 일어난 뒤에만 제공하며 같은 검색어로 다시 요청
 *
 * @param initialKeyword 서버가 조회한 검색어
 * @param initialResult 서버가 조회한 결과
 */
export function useSearchInPlace({
	initialKeyword,
	initialResult,
}: UseSearchInPlaceOptions) {
	const [view, setView] = useState<SearchView>({
		keyword: initialKeyword,
		result: initialResult,
		resultKeyword: initialKeyword,
		inPlace: false,
		restoring: false,
	});
	const viewRef = useRef(view);
	viewRef.current = view;
	const controllerRef = useRef<Nullable<AbortController>>(null);

	const load = useCallback(async (keyword: string, restoring = false) => {
		controllerRef.current?.abort();

		const controller = new AbortController();
		controllerRef.current = controller;

		setView((previous) => ({
			...previous,
			keyword,
			inPlace: true,
			restoring: previous.restoring || restoring,
		}));

		try {
			const result = await fetchBuildingSearchResult(
				keyword,
				controller.signal,
			);

			if (controllerRef.current !== controller) {
				return;
			}

			setView({
				keyword,
				result,
				resultKeyword: keyword,
				inPlace: true,
				restoring: false,
			});
		} catch {
			return;
		}
	}, []);

	const submit = useCallback(
		(value: string) => {
			const keyword = toKeyword(value);

			if (keyword === "") {
				return;
			}

			const sameKeyword =
				window.location.pathname === paths.search &&
				readUrlKeyword() === keyword;

			if (sameKeyword) {
				window.history.replaceState(null, "", paths.searchWithKeyword(keyword));
			} else {
				window.history.pushState(null, "", paths.searchWithKeyword(keyword));
			}

			document.title = toPageTitle(toSearchTitle(keyword));
			window.scrollTo(0, 0);
			void load(keyword);
		},
		[load],
	);

	const retry = useCallback(() => {
		void load(viewRef.current.keyword);
	}, [load]);

	let availableRetry: (() => void) | undefined;

	if (view.inPlace) {
		availableRetry = retry;
	}

	useLayoutEffect(() => {
		const urlKeyword = readUrlKeyword();

		if (urlKeyword !== "" && urlKeyword !== initialKeyword) {
			document.title = toPageTitle(toSearchTitle(urlKeyword));
			void load(urlKeyword, true);
		}

		return () => {
			controllerRef.current?.abort();
		};
	}, [initialKeyword, load]);

	useEffect(() => {
		const handlePopState = () => {
			if (window.location.pathname !== paths.search) {
				return;
			}

			const keyword = readUrlKeyword();

			if (keyword === "") {
				return;
			}

			document.title = toPageTitle(toSearchTitle(keyword));
			void load(keyword);
		};

		window.addEventListener("popstate", handlePopState);

		return () => {
			window.removeEventListener("popstate", handlePopState);
		};
	}, [load]);

	if (!view.inPlace) {
		return {
			keyword: initialKeyword,
			result: initialResult,
			resultKeyword: initialKeyword,
			restoring: false,
			submit,
			retry: availableRetry,
		};
	}

	return {
		keyword: view.keyword,
		result: view.result,
		resultKeyword: view.resultKeyword,
		restoring: view.restoring,
		submit,
		retry: availableRetry,
	};
}
