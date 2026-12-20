import { HStack, Text, VStack } from "@seed-design/react";
import { buildingRegisterCopy } from "@/entities/building/config/buildingRegisterCopy";
import { toBuildingRegisterItems } from "@/entities/building/lib/toBuildingRegisterItems";
import type { BuildingRegister } from "@/entities/building/model/buildingRegister";
import { buildingRegisterSectionStyles } from "@/pages/building/config/buildingRegisterSectionStyles";
import { commonCopy } from "@/shared/config/commonCopy";
import { formatYearMonth } from "@/shared/lib/dates/formatYearMonth";
import type { YearMonth } from "@/shared/lib/dates/yearMonth";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";
import type { ResponsiveVariant } from "@/shared/model/responsiveVariant";

const maxDongCount = 5;

interface BuildingRegisterSectionProps {
	layout: ResponsiveVariant;
	register: Nullable<BuildingRegister>;
	baseMonth: Nullable<YearMonth>;
}

/**
 * 건물 상세 > 건물 정보 영역
 *
 * - register가 null이면 출력하지 않음
 * - 동마다 한 줄씩 최대 5동까지 출력하고 동이 2개 이상일 때만 줄 앞에 동 이름 출력
 * - 영역 아래에 출처 "건축물대장"과 "{YYYY.MM} 기준" 출력, 기준 월이 없으면 기준 월 줄 생략
 *
 * @param layout 영역 모양과 글자 크기 결정
 * @param baseMonth 건축물대장 기준 월
 */
export default function BuildingRegisterSection({
	layout,
	register,
	baseMonth,
}: BuildingRegisterSectionProps) {
	const style = buildingRegisterSectionStyles[layout];

	if (!register) {
		return null;
	}

	const showDongName = register.dongs.length >= 2;

	return (
		<VStack data-area={`building-register-${layout}`} {...style.container}>
			{register.dongs.slice(0, maxDongCount).map((dong, index) => (
				<HStack
					// biome-ignore lint/suspicious/noArrayIndexKey: dongs have no unique id
					key={index}
					data-area="building-register-row"
					{...style.row}
				>
					{showDongName && (
						<Text {...style.dongName}>
							{dong.dongName ?? buildingRegisterCopy.empty}
						</Text>
					)}
					{toBuildingRegisterItems(dong).map((item, itemIndex) => (
						// biome-ignore lint/suspicious/noArrayIndexKey: items are fixed order
						<Text key={itemIndex} {...style.item}>
							{item}
						</Text>
					))}
				</HStack>
			))}
			<HStack data-area="building-register-footer" {...style.footer}>
				<Text {...style.source}>{buildingRegisterCopy.source}</Text>
				{baseMonth && (
					<Text {...style.baseMonth}>
						{`${formatYearMonth(baseMonth)} ${commonCopy.baseMonthSuffix}`}
					</Text>
				)}
			</HStack>
		</VStack>
	);
}
