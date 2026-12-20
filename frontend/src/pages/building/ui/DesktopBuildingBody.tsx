import { Grid, GridItem, VStack } from "@seed-design/react";
import type { BuildingDetail } from "@/entities/building/model/buildingDetail";
import type { NearbyDealsCondition } from "@/entities/building/model/nearbyDealsCondition";
import type { NearbyDealsLookupResult } from "@/entities/building/model/nearbyDealsLookupResult";
import { desktopBuildingBodyStyles } from "@/pages/building/config/desktopBuildingBodyStyles";
import BuildingRegisterSection from "@/pages/building/ui/BuildingRegisterSection";
import DealHistorySection from "@/pages/building/ui/DealHistorySection";
import ExternalLinks from "@/pages/building/ui/ExternalLinks";
import NearbyDealsSection from "@/pages/building/ui/NearbyDealsSection";
import type { YearMonth } from "@/shared/lib/dates/yearMonth";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";
import ContentContainer from "@/shared/ui/ContentContainer";

interface DesktopBuildingBodyProps {
	detail: BuildingDetail;
	condition: NearbyDealsCondition;
	resultCondition: NearbyDealsCondition;
	restoring: boolean;
	nearby: NearbyDealsLookupResult;
	rentDealBaseMonth: Nullable<YearMonth>;
	buildingRegisterBaseMonth: Nullable<YearMonth>;
}

/**
 * 건물 상세 > 데스크톱 본문
 *
 * - 콘텐츠 컨테이너 안에 본문 열, 380 폭 aside 열 출력(제목 줄은 BuildingTitle이 출력)
 * - 본문 열에 거래 이력 영역, 주변 거래 영역 순서로 출력
 * - aside에 건물 정보 영역, 외부 링크 영역 순서로 출력
 * - aside는 위 24에 붙어 따라오고 뷰포트보다 길면 안에서 스크롤
 */
export default function DesktopBuildingBody({
	detail,
	condition,
	resultCondition,
	restoring,
	nearby,
	rentDealBaseMonth,
	buildingRegisterBaseMonth,
}: DesktopBuildingBodyProps) {
	const style = desktopBuildingBodyStyles;

	return (
		<ContentContainer>
			<VStack {...style.container}>
				<Grid {...style.grid}>
					<GridItem data-area="building-main-column" {...style.mainCell}>
						<DealHistorySection layout="desktop" detail={detail} />
						<NearbyDealsSection
							layout="desktop"
							buildingId={detail.id}
							condition={condition}
							resultCondition={resultCondition}
							restoring={restoring}
							result={nearby}
							rentDealBaseMonth={rentDealBaseMonth}
						/>
					</GridItem>
					<GridItem as="aside" data-area="building-aside" {...style.asideCell}>
						<VStack {...style.aside}>
							<BuildingRegisterSection
								layout="desktop"
								register={detail.register}
								baseMonth={buildingRegisterBaseMonth}
							/>
							<ExternalLinks layout="desktop" />
						</VStack>
					</GridItem>
				</Grid>
			</VStack>
		</ContentContainer>
	);
}
