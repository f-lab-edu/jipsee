"use client";

import { VStack } from "@seed-design/react";
import { useSearchParams } from "next/navigation";
import { useSession } from "@/entities/session/model/useSession";
import { searchPageStyles } from "@/pages/search/config/searchPageStyles";
import { toKeyword } from "@/pages/search/lib/toKeyword";
import HomeBackLink from "@/pages/search/ui/HomeBackLink";
import SearchPanel from "@/pages/search/ui/SearchPanel";
import SearchScreen from "@/pages/search/ui/SearchScreen";
import ResultSkeleton from "@/shared/ui/ResultSkeleton";

/**
 * 검색 > 로딩 화면
 *
 * - 검색 화면과 같은 헤더, 검색 영역, 푸터 출력
 * - 결과 자리에 스켈레톤 출력
 */
export default function SearchSkeleton() {
	const searchParams = useSearchParams();
	const session = useSession();
	const keyword = toKeyword(searchParams?.get("keyword") ?? undefined);

	return (
		<SearchScreen keyword={keyword} invalid={false} session={session}>
			<VStack {...searchPageStyles.panelGroup}>
				<HomeBackLink />
				<SearchPanel
					keyword={keyword}
					baseMonth={null}
					showsNoticeOnMobile={false}
					invalid={false}
				/>
			</VStack>
			<ResultSkeleton />
		</SearchScreen>
	);
}
