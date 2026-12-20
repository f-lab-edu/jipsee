import { searchBuildings } from "@/entities/building/api/searchBuildings";
import { getRentDealBaseMonth } from "@/entities/dataSource/api/getRentDealBaseMonth";
import type { Session } from "@/entities/session/model/session";
import SearchInPlace from "@/pages/search/ui/SearchInPlace";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

interface SearchPageProps {
	keyword: string;
	session: Nullable<Session>;
}

/**
 * 검색 > 페이지
 *
 * - 검색 결과와 기준 월을 서버에서 조회해 제자리 조회 화면에 초기값으로 전달
 * - 화면 상태별 구성은 SearchInPlace가 담당
 *
 * @param keyword 비어 있지 않은 검색어
 */
export default async function SearchPage({
	keyword,
	session,
}: SearchPageProps) {
	const [baseMonth, result] = await Promise.all([
		getRentDealBaseMonth(),
		searchBuildings(keyword),
	]);

	return (
		<SearchInPlace
			key={keyword}
			keyword={keyword}
			result={result}
			baseMonth={baseMonth}
			session={session}
		/>
	);
}
