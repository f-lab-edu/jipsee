import { Box } from "@seed-design/react";
import type { ReactNode } from "react";
import { nearbyDealsOptions } from "@/entities/building/config/nearbyDealsOptions";
import type { NearbyDealsCondition } from "@/entities/building/model/nearbyDealsCondition";
import { nearbyDealsFilterStyles } from "@/features/filterNearbyDeals/config/nearbyDealsFilterStyles";
import { nearbyFilterLabels } from "@/features/filterNearbyDeals/config/nearbyFilterLabels";
import NearbyDealsFilterGroup from "@/features/filterNearbyDeals/ui/NearbyDealsFilterGroup";
import type { ResponsiveVariant } from "@/shared/model/responsiveVariant";

interface NearbyDealsFilterProps {
	layout: ResponsiveVariant;
	condition: NearbyDealsCondition;
	onChange: (change: Partial<NearbyDealsCondition>) => void;
	children?: ReactNode;
}

/**
 * 주변 거래 필터 > 필터 상자
 *
 * - 기간, 유형 그룹 순서로 출력
 * - 그룹 뒤에 자식을 마지막 줄로 출력
 * - 그룹을 가로로 출력하고 넘치면 줄바꿈
 * - 데스크톱은 배경 상자 안에 출력
 *
 * @param onChange 그룹에서 바뀐 조건 항목을 받는 함수
 * @param children 필터 상자 안 마지막 줄에 출력할 내용
 */
export default function NearbyDealsFilter({
	layout,
	condition,
	onChange,
	children,
}: NearbyDealsFilterProps) {
	const style = nearbyDealsFilterStyles[layout];
	const { groups, options: optionLabels } = nearbyFilterLabels;

	return (
		<Box data-area={`nearby-filter-${layout}`} {...style.container}>
			<NearbyDealsFilterGroup
				layout={layout}
				condition={condition}
				onChange={onChange}
				name="period"
				label={groups.period}
				options={nearbyDealsOptions.periods}
				optionLabels={optionLabels.period}
			/>
			<NearbyDealsFilterGroup
				layout={layout}
				condition={condition}
				onChange={onChange}
				name="type"
				label={groups.type}
				options={nearbyDealsOptions.types}
				optionLabels={optionLabels.type}
			/>
			{children}
		</Box>
	);
}
