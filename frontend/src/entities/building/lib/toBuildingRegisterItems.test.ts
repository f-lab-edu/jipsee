import { describe, expect, it } from "vitest";
import { toBuildingRegisterItems } from "@/entities/building/lib/toBuildingRegisterItems";
import type { BuildingRegisterDong } from "@/entities/building/model/buildingRegister";

const dong: BuildingRegisterDong = {
	dongName: null,
	useApprovalDate: "20150312",
	householdCount: 12,
	aboveGroundFloorCount: 5,
	undergroundFloorCount: 1,
	structureName: "철근콘크리트구조",
	passengerElevatorCount: 1,
	indoorSelfPropelledParkingCount: 8,
	seismicDesignApplied: "1",
};

describe("toBuildingRegisterItems", () => {
	it("값이 모두 있으면 항목 문구를 순서대로 반환함", () => {
		expect(toBuildingRegisterItems(dong)).toEqual([
			"2015년 사용승인",
			"12세대",
			"지상 5층, 지하 1층",
			"철근콘크리트구조",
			"승강기 1대",
			"주차 8대",
			"내진설계 적용",
		]);
	});

	it("지하 0이면 지상만, 승강기 0이면 승강기 없음, 주차 0이면 주차 0대, 내진설계 0이면 미적용으로 반환함", () => {
		expect(
			toBuildingRegisterItems({
				...dong,
				undergroundFloorCount: 0,
				passengerElevatorCount: 0,
				indoorSelfPropelledParkingCount: 0,
				seismicDesignApplied: "0",
			}),
		).toEqual([
			"2015년 사용승인",
			"12세대",
			"지상 5층",
			"철근콘크리트구조",
			"승강기 없음",
			"주차 0대",
			"내진설계 미적용",
		]);
	});

	it("값이 없는 항목은 -로 반환함", () => {
		expect(
			toBuildingRegisterItems({
				dongName: null,
				useApprovalDate: null,
				householdCount: null,
				aboveGroundFloorCount: null,
				undergroundFloorCount: null,
				structureName: null,
				passengerElevatorCount: null,
				indoorSelfPropelledParkingCount: null,
				seismicDesignApplied: null,
			}),
		).toEqual(["-", "-", "-", "-", "-", "-", "-"]);
	});
});
