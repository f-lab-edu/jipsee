import { VStack } from "@seed-design/react";
import { searchPageStyles } from "@/pages/search/config/searchPageStyles";
import HomeBackLink from "@/pages/search/ui/HomeBackLink";
import SearchPanel from "@/pages/search/ui/SearchPanel";
import type { YearMonth } from "@/shared/lib/dates/yearMonth";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

interface SearchPanelGroupProps {
	keyword: string;
	baseMonth: Nullable<YearMonth>;
	showsNoticeOnMobile: boolean;
	invalid: boolean;
}

/** 검색 > 홈으로 링크와 검색 영역 */
export default function SearchPanelGroup(props: SearchPanelGroupProps) {
	return (
		<VStack {...searchPageStyles.panelGroup}>
			<HomeBackLink />
			<SearchPanel {...props} />
		</VStack>
	);
}
