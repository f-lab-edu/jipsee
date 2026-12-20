"use client";

import { Text, VStack } from "@seed-design/react";
import type { NearbyDealsCondition } from "@/entities/building/model/nearbyDealsCondition";
import type { NearbyDealsLookupResult } from "@/entities/building/model/nearbyDealsLookupResult";
import NearbyDealsFilter from "@/features/filterNearbyDeals/ui/NearbyDealsFilter";
import { nearbyDealsCopy } from "@/pages/building/config/nearbyDealsCopy";
import { nearbyDealsSectionStyles } from "@/pages/building/config/nearbyDealsSectionStyles";
import { useNearbyDealsInPlaceActions } from "@/pages/building/model/useNearbyDealsInPlaceActions";
import NearbyDealsResult from "@/pages/building/ui/NearbyDealsResult";
import type { YearMonth } from "@/shared/lib/dates/yearMonth";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";
import type { ResponsiveVariant } from "@/shared/model/responsiveVariant";
import ResultSkeleton from "@/shared/ui/ResultSkeleton";

interface NearbyDealsSectionProps {
	layout: ResponsiveVariant;
	buildingId: string;
	condition: NearbyDealsCondition;
	resultCondition: NearbyDealsCondition;
	restoring: boolean;
	result: NearbyDealsLookupResult;
	rentDealBaseMonth: Nullable<YearMonth>;
}

export default function NearbyDealsSection({
	layout,
	buildingId,
	condition,
	resultCondition,
	restoring,
	result,
	rentDealBaseMonth,
}: NearbyDealsSectionProps) {
	const actions = useNearbyDealsInPlaceActions();
	const style = nearbyDealsSectionStyles[layout];
	const titleId = `nearby-deals-title-${layout}`;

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
			{restoring && <ResultSkeleton />}
			{!restoring && (
				<NearbyDealsResult
					layout={layout}
					buildingId={buildingId}
					resultCondition={resultCondition}
					result={result}
					rentDealBaseMonth={rentDealBaseMonth}
				/>
			)}
		</VStack>
	);
}
