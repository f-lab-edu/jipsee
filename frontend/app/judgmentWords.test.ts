// @vitest-environment node
import { describe, expect, it } from "vitest";
import { buildingAddressCopy } from "@/entities/building/config/buildingAddressCopy";
import { buildingDealCopy } from "@/entities/building/config/buildingDealCopy";
import { buildingTableRowCopy } from "@/entities/building/config/buildingTableRowCopy";
import { dataSourceCardCopy } from "@/entities/dataSource/config/dataSourceCardCopy";
import { dataSourceInfos } from "@/entities/dataSource/config/dataSourceInfos";
import { nearbyFilterLabels } from "@/features/filterNearbyDeals/config/nearbyFilterLabels";
import { loadMoreCopy } from "@/features/loadMoreBuildings/config/loadMoreCopy";
import { searchFormCopy } from "@/features/searchBuildings/config/searchFormCopy";
import { dealChartCopy } from "@/pages/building/config/dealChartCopy";
import { dealColumnCopy } from "@/pages/building/config/dealColumnCopy";
import { dealHistoryCopy } from "@/pages/building/config/dealHistoryCopy";
import { nearbyDealsCopy } from "@/pages/building/config/nearbyDealsCopy";
import { dataSourcesCopy } from "@/pages/policy/config/dataSourcesCopy";
import { buildingTableCopy } from "@/pages/search/config/buildingTableCopy";
import { noResultCopy } from "@/pages/search/config/noResultCopy";
import { searchTitleCopy } from "@/pages/search/config/searchTitleCopy";
import { backButtonCopy } from "@/shared/config/backButtonCopy";
import { commonCopy } from "@/shared/config/commonCopy";
import { introCopy } from "@/shared/config/introCopy";
import { statusActionCopy, statusCopy } from "@/shared/config/statusCopy";
import { searchGuideCopy } from "@/widgets/searchGuide/config/searchGuideCopy";

// PRD 표시 원칙 "판단 금지": 판단이나 결론을 나타내는 문구를 쓰지 않음 (적정, 위험, 이내, 가능 등)
const judgmentWords = ["적정", "위험", "이내", "가능"];

function collectTexts(value: unknown): string[] {
	if (typeof value === "string") {
		return [value];
	}

	if (typeof value === "object" && value !== null) {
		return Object.values(value).flatMap(collectTexts);
	}

	return [];
}

const phase1Copies = {
	buildingAddressCopy,
	buildingDealCopy,
	buildingTableRowCopy,
	dataSourceCardCopy,
	dataSourceInfos,
	nearbyFilterLabels,
	loadMoreCopy,
	searchFormCopy,
	dealChartCopy,
	dealColumnCopy,
	dealHistoryCopy,
	nearbyDealsCopy,
	dataSourcesCopy,
	buildingTableCopy,
	noResultCopy,
	searchTitleCopy,
	backButtonCopy,
	commonCopy,
	introCopy,
	statusCopy,
	statusActionCopy,
	searchGuideCopy,
};

describe("1단계 화면 문구의 판단 금지", () => {
	it.each(Object.entries(phase1Copies))(
		"%s에 적정, 위험, 이내, 가능이 없음",
		(_name, copy) => {
			const texts = collectTexts(copy);

			expect(texts.length).toBeGreaterThan(0);
			for (const text of texts) {
				for (const word of judgmentWords) {
					expect(text, `"${text}"에 "${word}"가 있음`).not.toContain(word);
				}
			}
		},
	);
});
