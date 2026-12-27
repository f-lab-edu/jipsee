"use client";

import { Box } from "@seed-design/react";
import { useSession } from "@/entities/session/model/useSession";
import { searchPageStyles } from "@/pages/search/config/searchPageStyles";
import SearchPanelGroup from "@/pages/search/ui/SearchPanelGroup";
import SearchScreen from "@/pages/search/ui/SearchScreen";
import ResultSkeleton from "@/shared/ui/ResultSkeleton";

interface SearchSkeletonProps {
	keyword: string;
}

/**
 * 검색 > 로딩 화면
 *
 * - 검색 화면과 같은 헤더, 검색 영역, 푸터 출력
 * - 결과 자리에 스켈레톤 출력
 */
export default function SearchSkeleton({ keyword }: SearchSkeletonProps) {
	const session = useSession();

	return (
		<SearchScreen keyword={keyword} invalid={false} session={session}>
			<SearchPanelGroup
				keyword={keyword}
				baseMonth={null}
				showsNoticeOnMobile={false}
				invalid={false}
			/>
			<Box
				data-testid="search-route-loading"
				{...searchPageStyles.skeletonCell}
			>
				<ResultSkeleton />
			</Box>
		</SearchScreen>
	);
}
