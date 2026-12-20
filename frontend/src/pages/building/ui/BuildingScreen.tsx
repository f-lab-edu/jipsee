"use client";

import { VStack } from "@seed-design/react";
import type { BuildingDetail } from "@/entities/building/model/buildingDetail";
import type { NearbyDealsCondition } from "@/entities/building/model/nearbyDealsCondition";
import type { NearbyDealsLookupResult } from "@/entities/building/model/nearbyDealsLookupResult";
import type { Session } from "@/entities/session/model/session";
import { toNearbyFilterHref } from "@/features/filterNearbyDeals/lib/toNearbyFilterHref";
import { buildingScreenStyles } from "@/pages/building/config/buildingScreenStyles";
import { NearbyDealsInPlaceContext } from "@/pages/building/model/nearbyDealsInPlaceContext";
import { useNearbyDealsInPlace } from "@/pages/building/model/useNearbyDealsInPlace";
import BuildingTitle from "@/pages/building/ui/BuildingTitle";
import DesktopBuildingBody from "@/pages/building/ui/DesktopBuildingBody";
import MobileBuildingBody from "@/pages/building/ui/MobileBuildingBody";
import type { YearMonth } from "@/shared/lib/dates/yearMonth";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";
import PageColumn from "@/shared/ui/PageColumn";
import ResponsiveLayout from "@/shared/ui/ResponsiveLayout";
import BottomNav from "@/widgets/bottomNav/ui/BottomNav";
import Footer from "@/widgets/footer/ui/Footer";
import BuildingHeader from "@/widgets/header/ui/BuildingHeader";

interface BuildingScreenProps {
	detail: BuildingDetail;
	condition: NearbyDealsCondition;
	nearby: NearbyDealsLookupResult;
	rentDealBaseMonth: Nullable<YearMonth>;
	buildingRegisterBaseMonth: Nullable<YearMonth>;
	session: Nullable<Session>;
}

/**
 * 건물 상세 > 화면 뼈대
 *
 * - 헤더, 본문, 푸터 순서로 열 안에 출력
 * - 본문은 제목 하나와 모바일, 데스크톱 본문 순서로 출력
 * - 1280 미만에서 열은 흰색이고, 열의 마지막 자식으로 하단 내비게이션 출력
 * - 서버가 조회한 주변 거래 조건과 결과로 시작해 조건 변경과 뒤로 가기, 앞으로 가기를 페이지 요청 없이 BFF로 조회
 * - 현재 주변 거래 조건과 결과를 모바일, 데스크톱 본문에 전달하고 조건 변경과 다시 시도 함수를 컨텍스트로 제공
 */
export default function BuildingScreen({
	detail,
	condition: initialCondition,
	nearby: initialNearby,
	rentDealBaseMonth,
	buildingRegisterBaseMonth,
	session,
}: BuildingScreenProps) {
	const inPlace = useNearbyDealsInPlace({
		buildingId: detail.id,
		initialCondition,
		initialResult: initialNearby,
	});
	const { condition, result, resultCondition, restoring, change, retry } =
		inPlace;
	const style = buildingScreenStyles;

	return (
		<NearbyDealsInPlaceContext.Provider value={{ change, retry }}>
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
				<VStack as="main" data-area="main" {...style.main}>
					<BuildingTitle name={detail.name} address={detail.address} />
					<ResponsiveLayout
						testId="building-body"
						mobile={
							<MobileBuildingBody
								detail={detail}
								condition={condition}
								resultCondition={resultCondition}
								restoring={restoring}
								nearby={result}
								rentDealBaseMonth={rentDealBaseMonth}
								buildingRegisterBaseMonth={buildingRegisterBaseMonth}
							/>
						}
						desktop={
							<DesktopBuildingBody
								detail={detail}
								condition={condition}
								resultCondition={resultCondition}
								restoring={restoring}
								nearby={result}
								rentDealBaseMonth={rentDealBaseMonth}
								buildingRegisterBaseMonth={buildingRegisterBaseMonth}
							/>
						}
					/>
				</VStack>
				<Footer />
				<BottomNav session={session} />
			</PageColumn>
		</NearbyDealsInPlaceContext.Provider>
	);
}
