import { render, screen, within } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import type { BuildingDeal } from "@/entities/building/model/buildingDeal";
import type { BuildingDetail } from "@/entities/building/model/buildingDetail";
import DealHistorySection from "@/pages/building/ui/DealHistorySection";
import type { YearMonth } from "@/shared/lib/dates/yearMonth";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

const wolse: BuildingDeal = {
	id: "wolse-1",
	month: { year: 2026, month: 5 },
	type: "wolse",
	contract: "new",
	exclusiveArea: 40,
	amount: 3000,
	monthlyRent: 50,
	cancelled: false,
};
const baseDetail: BuildingDetail = {
	id: "11440-망원동-12-3",
	name: "망원빌라",
	address: "마포구 망원동 12-3",
	deals: [],
};
const rentDealBaseMonth = { year: 2026, month: 9 };

function renderSection(
	detail: BuildingDetail,
	baseMonth: Nullable<YearMonth> = rentDealBaseMonth,
) {
	render(
		<DealHistorySection
			layout="mobile"
			detail={detail}
			rentDealBaseMonth={baseMonth}
		/>,
	);
}

describe("DealHistorySection", () => {
	it("거래가 없으면 제목만 출력함", () => {
		renderSection(baseDetail);

		expect(screen.getByRole("heading", { name: "거래 이력" })).toBeTruthy();
		expect(screen.queryByRole("img")).toBeNull();
		expect(screen.queryByRole("list")).toBeNull();
	});

	it("월세 거래만 있으면 그래프와 범례 없이 목록만 출력함", () => {
		renderSection({
			...baseDetail,
			deals: [wolse, { ...wolse, id: "wolse-2" }],
		});

		expect(screen.queryByRole("img")).toBeNull();
		expect(screen.queryByText("월세는 목록에서 확인해요")).toBeNull();
		expect(screen.getAllByRole("listitem")).toHaveLength(2);
	});

	it("전세와 매매 거래가 있으면 그래프와 범례를 출력하고 월세는 목록에만 출력함", () => {
		const jeonse: BuildingDeal = {
			...wolse,
			id: "jeonse-1",
			type: "jeonse",
			monthlyRent: null,
			amount: 25000,
		};

		renderSection({
			...baseDetail,
			deals: [jeonse, { ...jeonse, id: "sale-2", type: "sale" }, wolse],
		});

		expect(screen.getByRole("img").getAttribute("aria-label")).toBe(
			"거래 금액 점 그래프, 전세 1건, 매매 1건",
		);
		const legend = document.querySelector<HTMLElement>(
			'[data-area="deal-chart-legend-mobile"]',
		);
		for (const label of ["전세", "매매", "갱신", "해제"]) {
			expect(within(legend as HTMLElement).getByText(label)).toBeTruthy();
		}
		expect(screen.getByText("월세는 목록에서 확인해요")).toBeTruthy();
		expect(screen.getAllByRole("listitem")).toHaveLength(3);
	});
});
