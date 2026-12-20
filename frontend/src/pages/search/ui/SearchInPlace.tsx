"use client";

import { Box, VStack } from "@seed-design/react";
import type { BuildingSearchResult } from "@/entities/building/model/buildingSearchResult";
import type { Session } from "@/entities/session/model/session";
import { SearchSubmitContext } from "@/features/searchBuildings/model/searchSubmitContext";
import { searchPageStyles } from "@/pages/search/config/searchPageStyles";
import { toSearchState } from "@/pages/search/lib/toSearchState";
import { useSearchInPlace } from "@/pages/search/model/useSearchInPlace";
import HomeBackLink from "@/pages/search/ui/HomeBackLink";
import NoResultNotice from "@/pages/search/ui/NoResultNotice";
import SearchPanel from "@/pages/search/ui/SearchPanel";
import SearchResult from "@/pages/search/ui/SearchResult";
import SearchScreen from "@/pages/search/ui/SearchScreen";
import type { YearMonth } from "@/shared/lib/dates/yearMonth";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";
import PartialStatusPanel from "@/shared/ui/PartialStatusPanel";
import SearchGuide from "@/widgets/searchGuide/ui/SearchGuide";

interface SearchInPlaceProps {
	keyword: string;
	result: BuildingSearchResult;
	baseMonth: Nullable<YearMonth>;
	session: Nullable<Session>;
}

/**
 * 검색 > 제자리 조회 화면
 *
 * - 서버가 조회한 검색어와 결과로 시작하고, 검색 제출과 뒤로 가기, 앞으로 가기는 페이지 요청 없이 BFF를 호출해 결과 영역만 바꿈
 * - 결과로 화면 상태를 한 번 정해 상태별로 화면 구성
 * - 모든 상태에서 홈으로 링크와 검색 영역 출력
 * - found에서만 모바일 기준 월 안내와 검색 결과 목록 출력
 * - noResult에서는 검색 영역 아래에 결과 없음 안내만 출력
 * - error와 tooManyRequests에서는 검색 영역 아래 결과 영역만 영역 상태로 대신 출력(화면 전체를 바꾸지 않음)
 * - 제자리 조회가 일어난 뒤의 영역 상태는 다시 시도할 때 같은 BFF 요청을 다시 보냄
 * - queryTooShort에서는 검색창에 오류 줄과 검색 안내 출력
 *
 * @param keyword 서버가 조회한 검색어
 * @param result 서버가 조회한 결과
 */
export default function SearchInPlace({
	keyword: initialKeyword,
	result: initialResult,
	baseMonth,
	session,
}: SearchInPlaceProps) {
	const { keyword, result, resultKeyword, submit, retry } = useSearchInPlace({
		initialKeyword,
		initialResult,
	});
	const style = searchPageStyles;
	const state = toSearchState(result);
	const invalid = state === "queryTooShort";
	const searchPanel = (
		<VStack {...style.panelGroup}>
			<HomeBackLink />
			<SearchPanel
				keyword={keyword}
				baseMonth={baseMonth}
				showsNoticeOnMobile={state === "found"}
				invalid={invalid}
			/>
		</VStack>
	);

	return (
		<SearchSubmitContext.Provider value={submit}>
			<SearchScreen keyword={keyword} invalid={invalid} session={session}>
				{searchPanel}
				{state === "found" && (
					<SearchResult keyword={resultKeyword} result={result} />
				)}
				{state === "noResult" && <NoResultNotice />}
				{(state === "error" || state === "tooManyRequests") && (
					<PartialStatusPanel kind={state} onRetry={retry} />
				)}
				{state === "queryTooShort" && (
					<Box {...style.guideCell}>
						<SearchGuide baseMonth={baseMonth} />
					</Box>
				)}
			</SearchScreen>
		</SearchSubmitContext.Provider>
	);
}
