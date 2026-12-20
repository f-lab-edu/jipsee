import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import NearbyDealsFilterGroup from "@/features/filterNearbyDeals/ui/NearbyDealsFilterGroup";

const push = vi.fn();
const navigation = vi.hoisted(() => ({ search: "" }));

vi.mock("next/navigation", () => ({
	useRouter: () => ({ push }),
	useSearchParams: () => new URLSearchParams(navigation.search),
}));

vi.stubGlobal(
	"ResizeObserver",
	class {
		observe() {}
		unobserve() {}
		disconnect() {}
	},
);

function renderPeriodGroup() {
	render(
		<NearbyDealsFilterGroup
			layout="mobile"
			buildingId="11440-망원동-12-3"
			condition={{ period: 12, type: "jeonse" }}
			name="period"
			label="기간"
			options={[6, 12, 24]}
			optionLabels={{ 6: "6개월", 12: "12개월", 24: "24개월" }}
		/>,
	);
}

describe("NearbyDealsFilterGroup", () => {
	it("현재 조건 값을 선택 상자에 보여 줌", () => {
		renderPeriodGroup();

		expect(
			screen.getByRole("combobox", { name: "기간" }).textContent,
		).toContain("12개월");
	});

	it("다른 값을 고르면 바뀐 조건의 주소로 스크롤 없이 이동함", () => {
		push.mockClear();
		renderPeriodGroup();

		fireEvent.click(screen.getByRole("combobox", { name: "기간" }));
		fireEvent.click(screen.getByRole("option", { name: "24개월" }));

		expect(push).toHaveBeenCalledWith(
			"/buildings/11440-%EB%A7%9D%EC%9B%90%EB%8F%99-12-3?period=24&type=jeonse",
			{
				scroll: false,
			},
		);
	});

	it("거래 이력 필터 쿼리가 있으면 기간을 바꿔도 그 쿼리를 유지한 주소로 이동함", () => {
		push.mockClear();
		navigation.search = "period=12&type=jeonse&dealAreas=84";
		renderPeriodGroup();

		fireEvent.click(screen.getByRole("combobox", { name: "기간" }));
		fireEvent.click(screen.getByRole("option", { name: "24개월" }));

		expect(push).toHaveBeenCalledWith(
			"/buildings/11440-%EB%A7%9D%EC%9B%90%EB%8F%99-12-3?period=24&type=jeonse&dealAreas=84",
			{ scroll: false },
		);
		navigation.search = "";
	});

	it("현재 값을 다시 고르면 이동하지 않음", () => {
		push.mockClear();
		renderPeriodGroup();

		fireEvent.click(screen.getByRole("combobox", { name: "기간" }));
		fireEvent.click(screen.getByRole("option", { name: "12개월" }));

		expect(push).not.toHaveBeenCalled();
	});
});
