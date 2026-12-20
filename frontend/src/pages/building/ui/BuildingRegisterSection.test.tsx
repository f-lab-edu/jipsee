import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import type {
	BuildingRegister,
	BuildingRegisterDong,
} from "@/entities/building/model/buildingRegister";
import BuildingRegisterSection from "@/pages/building/ui/BuildingRegisterSection";

function dong(dongName: string | null): BuildingRegisterDong {
	return {
		dongName,
		useApprovalDate: "20150312",
		householdCount: 12,
		aboveGroundFloorCount: 5,
		undergroundFloorCount: 1,
		structureName: "철근콘크리트구조",
		passengerElevatorCount: 1,
		indoorSelfPropelledParkingCount: 8,
		seismicDesignApplied: "1",
	};
}

function register(names: (string | null)[]): BuildingRegister {
	return { dongs: names.map(dong) };
}

describe("BuildingRegisterSection", () => {
	it("register가 null이면 아무것도 출력하지 않음", () => {
		const { container } = render(
			<BuildingRegisterSection
				layout="mobile"
				register={null}
				baseMonth={{ year: 2026, month: 8 }}
			/>,
		);

		expect(container.firstChild).toBeNull();
	});

	it("동이 1개이면 동 이름 없이 항목과 출처, 기준 월을 출력함", () => {
		render(
			<BuildingRegisterSection
				layout="mobile"
				register={register(["101동"])}
				baseMonth={{ year: 2026, month: 8 }}
			/>,
		);

		expect(screen.queryByText("101동")).toBeNull();
		expect(screen.getByText("2015년 사용승인")).toBeDefined();
		expect(screen.getByText("12세대")).toBeDefined();
		expect(screen.getByText("지상 5층, 지하 1층")).toBeDefined();
		expect(screen.getByText("철근콘크리트구조")).toBeDefined();
		expect(screen.getByText("승강기 1대")).toBeDefined();
		expect(screen.getByText("주차 8대")).toBeDefined();
		expect(screen.getByText("내진설계 적용")).toBeDefined();
		expect(screen.getByText("건축물대장")).toBeDefined();
		expect(screen.getByText("2026.08 기준")).toBeDefined();
	});

	it("동이 2개 이상이면 줄마다 동 이름을 앞에 출력함", () => {
		render(
			<BuildingRegisterSection
				layout="desktop"
				register={register(["101동", "102동"])}
				baseMonth={{ year: 2026, month: 8 }}
			/>,
		);

		expect(screen.getByText("101동")).toBeDefined();
		expect(screen.getByText("102동")).toBeDefined();
		expect(screen.getAllByText("12세대")).toHaveLength(2);
	});

	it("동이 6개이면 5동까지만 출력함", () => {
		render(
			<BuildingRegisterSection
				layout="mobile"
				register={register(["1동", "2동", "3동", "4동", "5동", "6동"])}
				baseMonth={{ year: 2026, month: 8 }}
			/>,
		);

		expect(screen.getAllByText("12세대")).toHaveLength(5);
		expect(screen.queryByText("6동")).toBeNull();
	});

	it("기준 월이 null이면 기준 월 줄은 출력하지 않고 출처는 출력함", () => {
		render(
			<BuildingRegisterSection
				layout="mobile"
				register={register([null])}
				baseMonth={null}
			/>,
		);

		expect(screen.getByText("건축물대장")).toBeDefined();
		expect(screen.queryByText(/기준$/)).toBeNull();
	});
});
