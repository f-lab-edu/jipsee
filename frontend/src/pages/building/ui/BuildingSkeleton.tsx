import { Box, VStack } from "@seed-design/react";
import type { BuildingDetail } from "@/entities/building/model/buildingDetail";
import type { NearbyDealsCondition } from "@/entities/building/model/nearbyDealsCondition";
import type { Session } from "@/entities/session/model/session";
import { toNearbyFilterHref } from "@/features/filterNearbyDeals/lib/toNearbyFilterHref";
import { buildingScreenStyles } from "@/pages/building/config/buildingScreenStyles";
import { desktopBuildingBodyStyles } from "@/pages/building/config/desktopBuildingBodyStyles";
import { nearbyDealsSectionStyles } from "@/pages/building/config/nearbyDealsSectionStyles";
import BuildingTitle from "@/pages/building/ui/BuildingTitle";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";
import ContentContainer from "@/shared/ui/ContentContainer";
import PageColumn from "@/shared/ui/PageColumn";
import ResponsiveLayout from "@/shared/ui/ResponsiveLayout";
import ResultSkeleton from "@/shared/ui/ResultSkeleton";
import BottomNav from "@/widgets/bottomNav/ui/BottomNav";
import Footer from "@/widgets/footer/ui/Footer";
import BuildingHeader from "@/widgets/header/ui/BuildingHeader";

interface BuildingSkeletonProps {
	detail: BuildingDetail;
	condition: NearbyDealsCondition;
	session: Nullable<Session>;
}

/**
 * 건물 상세 > 로딩 화면
 *
 * - 건물 상세 화면과 같은 헤더, 제목, 푸터, 하단 내비게이션 출력
 * - 본문 자리에 스켈레톤 출력
 */
export default function BuildingSkeleton({
	detail,
	condition,
	session,
}: BuildingSkeletonProps) {
	return (
		<PageColumn>
			<BuildingHeader
				session={session}
				currentPath={toNearbyFilterHref(
					detail.id,
					condition,
					{},
					new URLSearchParams(),
				)}
			/>
			<VStack as="main" data-area="main" {...buildingScreenStyles.main}>
				<BuildingTitle name={detail.name} address={detail.address} />
				<ResponsiveLayout
					testId="building-skeleton"
					mobile={
						<Box {...nearbyDealsSectionStyles.mobile.section}>
							<ResultSkeleton />
						</Box>
					}
					desktop={
						<ContentContainer>
							<VStack {...desktopBuildingBodyStyles.container}>
								<ResultSkeleton />
							</VStack>
						</ContentContainer>
					}
				/>
			</VStack>
			<Footer />
			<BottomNav session={session} />
		</PageColumn>
	);
}
