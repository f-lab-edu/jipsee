import type { BuildingDetail } from "@/entities/building/model/buildingDetail";
import type { NearbyDealsCondition } from "@/entities/building/model/nearbyDealsCondition";
import type { NearbyDealsLookupResult } from "@/entities/building/model/nearbyDealsLookupResult";
import BuildingRegisterSection from "@/pages/building/ui/BuildingRegisterSection";
import DealHistorySection from "@/pages/building/ui/DealHistorySection";
import ExternalLinks from "@/pages/building/ui/ExternalLinks";
import NearbyDealsSection from "@/pages/building/ui/NearbyDealsSection";
import SectionDivider from "@/pages/building/ui/SectionDivider";
import type { YearMonth } from "@/shared/lib/dates/yearMonth";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

interface MobileBuildingBodyProps {
	detail: BuildingDetail;
	condition: NearbyDealsCondition;
	resultCondition: NearbyDealsCondition;
	restoring: boolean;
	nearby: NearbyDealsLookupResult;
	rentDealBaseMonth: Nullable<YearMonth>;
	buildingRegisterBaseMonth: Nullable<YearMonth>;
}

/**
 * 건물 상세 > 모바일 본문
 *
 * - 외부 링크 영역, (건물 정보가 있으면 구분 띠, 건물 정보 영역), 구분 띠, 거래 이력 영역, 구분 띠, 주변 거래 영역 순서로 출력
 * - 카드 모양은 main이 정하므로 감싸는 요소 없이 출력
 */
export default function MobileBuildingBody({
	detail,
	condition,
	resultCondition,
	restoring,
	nearby,
	rentDealBaseMonth,
	buildingRegisterBaseMonth,
}: MobileBuildingBodyProps) {
	return (
		<>
			<ExternalLinks layout="mobile" />
			{detail.register && (
				<>
					<SectionDivider area="section-divider-register" />
					<BuildingRegisterSection
						layout="mobile"
						register={detail.register}
						baseMonth={buildingRegisterBaseMonth}
					/>
				</>
			)}
			<SectionDivider area="section-divider-history" />
			<DealHistorySection layout="mobile" detail={detail} />
			<SectionDivider area="section-divider-nearby" />
			<NearbyDealsSection
				layout="mobile"
				buildingId={detail.id}
				condition={condition}
				resultCondition={resultCondition}
				restoring={restoring}
				result={nearby}
				rentDealBaseMonth={rentDealBaseMonth}
			/>
		</>
	);
}
