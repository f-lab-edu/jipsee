"use client";

import IconChevronDownFill from "@karrotmarket/react-monochrome-icon/IconChevronDownFill";
import {
	Box,
	SelectContent,
	SelectItem,
	SelectItemBody,
	SelectItemLabel,
	SelectPositioner,
	SelectRoot,
	SelectScrollArea,
	SelectSuffixIcon,
	SelectTrigger,
	SelectValue,
	Text,
} from "@seed-design/react";
import type { NearbyDealsCondition } from "@/entities/building/model/nearbyDealsCondition";
import { nearbyDealsFilterStyles } from "@/features/filterNearbyDeals/config/nearbyDealsFilterStyles";
import type { ResponsiveVariant } from "@/shared/model/responsiveVariant";

interface NearbyDealsFilterGroupProps<Name extends keyof NearbyDealsCondition> {
	layout: ResponsiveVariant;
	condition: NearbyDealsCondition;
	name: Name;
	label: string;
	options: readonly NearbyDealsCondition[Name][];
	optionLabels: Record<NearbyDealsCondition[Name], string>;
	onChange: (change: Partial<NearbyDealsCondition>) => void;
}

/**
 * 주변 거래 필터 > 그룹
 *
 * - 라벨과 선택 상자를 한 줄로 출력
 * - 라벨과 선택 상자를 `role="group"`으로 두고 라벨 이름을 연결
 * - 선택 상자는 현재 조건 값을 보여 주고, 누르면 선택지 목록을 출력
 * - 다른 값을 고르면 바뀐 조건을 onChange로 알림
 *
 * @param name 이 그룹이 바꾸는 조건 항목
 * @param onChange 바뀐 조건 항목을 받는 함수
 */
export default function NearbyDealsFilterGroup<
	Name extends keyof NearbyDealsCondition,
>({
	layout,
	condition,
	name,
	label,
	options,
	optionLabels,
	onChange,
}: NearbyDealsFilterGroupProps<Name>) {
	const style = nearbyDealsFilterStyles[layout];
	const labelId = `nearby-filter-${name}-${layout}`;

	const handleValueChange = ([value]: string[]) => {
		const option = options.find((candidate) => String(candidate) === value);

		if (option === undefined) {
			return;
		}

		onChange({ [name]: option });
	};

	return (
		<Box
			role="group"
			aria-labelledby={labelId}
			data-area={labelId}
			{...style.group}
		>
			<Box {...style.labelCell}>
				<Text id={labelId} {...style.groupLabel}>
					{label}
				</Text>
			</Box>
			<Box {...style.select}>
				<SelectRoot
					value={[String(condition[name])]}
					onValueChange={handleValueChange}
				>
					<SelectTrigger size="responsive" aria-labelledby={labelId}>
						<SelectValue />
						<SelectSuffixIcon svg={<IconChevronDownFill />} />
					</SelectTrigger>
					<SelectPositioner>
						<SelectContent>
							<SelectScrollArea>
								{options.map((option) => (
									<SelectItem
										key={option}
										value={String(option)}
										label={optionLabels[option]}
									>
										<SelectItemBody>
											<SelectItemLabel />
										</SelectItemBody>
									</SelectItem>
								))}
							</SelectScrollArea>
						</SelectContent>
					</SelectPositioner>
				</SelectRoot>
			</Box>
		</Box>
	);
}
