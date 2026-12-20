"use client";

import { Text, VStack } from "@seed-design/react";
import type { NearbyDealsCondition } from "@/entities/building/model/nearbyDealsCondition";
import type { NearbyDealsLookupResult } from "@/entities/building/model/nearbyDealsLookupResult";
import NearbyDealsFilter from "@/features/filterNearbyDeals/ui/NearbyDealsFilter";
import { nearbyDealsCopy } from "@/pages/building/config/nearbyDealsCopy";
import { nearbyDealsSectionStyles } from "@/pages/building/config/nearbyDealsSectionStyles";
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

interface NearbyDealsSectionProps {
	layout: ResponsiveVariant;
	buildingId: string;
	condition: NearbyDealsCondition;
	resultCondition: NearbyDealsCondition;
	result: NearbyDealsLookupResult;
	rentDealBaseMonth: Nullable<YearMonth>;
}

export default function NearbyDealsSection({
	layout,
	buildingId,
	condition,
	resultCondition,
	result,
	rentDealBaseMonth,
}: NearbyDealsSectionProps) {
	const actions = useNearbyDealsInPlaceActions();
	const style = nearbyDealsSectionStyles[layout];
	const titleId = `nearby-deals-title-${layout}`;

	const noticeTitle =
		result.kind === "found" ? toNearbyNoticeTitle(result.totalCount) : null;

	return (
		<VStack
			as="section"
			aria-labelledby={titleId}
			data-area={`nearby-deals-${layout}`}
			{...style.section}
		>
			<Text as="h2" id={titleId} {...style.title}>
				{nearbyDealsCopy.title}
			</Text>
			<NearbyDealsFilter
				layout={layout}
				condition={condition}
				onChange={actions.change}
			/>
			{result.kind === "failed" || result.kind === "tooManyRequests" ? (
				<PartialStatus
					layout={layout}
					kind={nearbyDealsStatusKind[result.kind]}
					onRetry={actions.retry}
				/>
			) : (
				<>
					<NearbyDealsSummary
						layout={layout}
						count={result.totalCount}
						baseMonth={rentDealBaseMonth}
					/>
					{noticeTitle && (
						<NearbyDealsNotice layout={layout} title={noticeTitle} />
					)}
					<NearbyDealListMore
						key={`${buildingId}-${resultCondition.period}-${resultCondition.type}`}
						layout={layout}
						buildingId={buildingId}
						condition={resultCondition}
						deals={result.deals}
						hasNext={result.hasNext}
					/>
				</>
			)}
		</VStack>
	);
}
