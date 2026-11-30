import { describe, expect, it } from "vitest";
import type { BuildingDeal } from "@/entities/building/model/buildingDeal";
import { toChartAxis } from "@/pages/building/lib/toChartAxis";
import { toChartDeals } from "@/pages/building/lib/toChartDeals";
import { toChartPoints } from "@/pages/building/lib/toChartPoints";

const jeonse: BuildingDeal = {
	id: "jeonse-1",
	month: { year: 2026, month: 8 },
	type: "jeonse",
	contract: "new",
	exclusiveArea: 42,
	amount: 25000,
	monthlyRent: null,
	cancelled: false,
};
const renewal: BuildingDeal = {
	...jeonse,
	id: "jeonse-2",
	contract: "renewal",
	amount: 26000,
};
const cancelledSale: BuildingDeal = {
	...jeonse,
	id: "sale-3",
	type: "sale",
	amount: 40000,
	cancelled: true,
};
const wolse: BuildingDeal = {
	...jeonse,
	id: "wolse-4",
	type: "wolse",
	amount: 3000,
	monthlyRent: 50,
};

function toPoints(deals: BuildingDeal[]) {
	const chartDeals = toChartDeals(deals);
	const axis = toChartAxis(chartDeals, 2026);

	if (axis === null) {
		return [];
	}

	return toChartPoints(chartDeals, axis);
}

describe("toChartPoints", () => {
	it("전세와 매매 거래마다 점 하나를 만들고 월세 거래는 점을 만들지 않음", () => {
		const points = toPoints([jeonse, renewal, cancelledSale, wolse]);

		expect(points.map(({ dealId }) => dealId)).toEqual([
			"jeonse-1",
			"jeonse-2",
			"sale-3",
		]);
	});

	it("거래 상태에 맞는 마커 종류를 채움", () => {
		const kinds = toPoints([jeonse, renewal, cancelledSale]).map(
			({ dealType, dealId, markerKind }) => [dealType, dealId, markerKind],
		);

		expect(kinds).toEqual([
			["jeonse", "jeonse-1", "default"],
			["jeonse", "jeonse-2", "renewal"],
			["sale", "sale-3", "cancelled"],
		]);
	});

	it("월세 거래만 있으면 점이 없음", () => {
		expect(toPoints([wolse])).toEqual([]);
	});
});
