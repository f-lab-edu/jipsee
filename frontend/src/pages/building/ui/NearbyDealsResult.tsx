"use client";

import type { NearbyDealsCondition } from "@/entities/building/model/nearbyDealsCondition";
import type { NearbyDealsLookupResult } from "@/entities/building/model/nearbyDealsLookupResult";
import { nearbyDealsStatusKind } from "@/pages/building/config/nearbyDealsStatusKind";
import { toNearbyNoticeTitle } from "@/pages/building/lib/toNearbyNoticeTitle";
import { useNearbyDealsInPlaceActions } from "@/pages/building/model/useNearbyDealsInPlaceActions";
import NearbyDealListMore from "@/pages/building/ui/NearbyDealListMore";
import NearbyDealsNotice from "@/pages/building/ui/NearbyDealsNotice";
import NearbyDealsSummary from "@/pages/building/ui/NearbyDealsSummary";
import type { YearMonth } from "@/shared/lib/dates/yearMonth";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";
import type { ResponsiveVariant } from "@/shared/model/responsiveVariant";
import PartialStatus from "@/shared/ui/PartialStatus";

interface NearbyDealsResultProps {
	layout: ResponsiveVariant;
	buildingId: string;
	resultCondition: NearbyDealsCondition;
	result: NearbyDealsLookupResult;
	rentDealBaseMonth: Nullable<YearMonth>;
}

/**
 * 건물 상세 > 주변 거래 결과 영역
 *
 * - failed와 tooManyRequests이면 영역 상태만 출력하고 다시 시도는 제자리 조회의 retry 호출
 * - 그 밖에는 건수 요약, 안내, 거래 목록 순서로 출력
 * - 거래 목록은 결과를 조회한 조건이 바뀔 때마다 처음부터 다시 시작
 */
export default function NearbyDealsResult({
	layout,
	buildingId,
	resultCondition,
	result,
	rentDealBaseMonth,
}: NearbyDealsResultProps) {
	const actions = useNearbyDealsInPlaceActions();

	if (result.kind === "failed" || result.kind === "tooManyRequests") {
		return (
			<PartialStatus
				layout={layout}
				kind={nearbyDealsStatusKind[result.kind]}
				onRetry={actions.retry}
			/>
		);
	}

	const noticeTitle =
		result.kind === "found" ? toNearbyNoticeTitle(result.totalCount) : null;

	return (
		<>
			<NearbyDealsSummary
				layout={layout}
				count={result.totalCount}
				baseMonth={rentDealBaseMonth}
			/>
			{noticeTitle && <NearbyDealsNotice layout={layout} title={noticeTitle} />}
			<NearbyDealListMore
				key={`${buildingId}-${resultCondition.period}-${resultCondition.type}`}
				layout={layout}
				buildingId={buildingId}
				condition={resultCondition}
				deals={result.deals}
				hasNext={result.hasNext}
			/>
		</>
	);
}
