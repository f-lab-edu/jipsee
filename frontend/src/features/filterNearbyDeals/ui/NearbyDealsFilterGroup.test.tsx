import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import NearbyDealsFilterGroup from "@/features/filterNearbyDeals/ui/NearbyDealsFilterGroup";

const onChange = vi.fn();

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
			condition={{ period: 12, type: "jeonse" }}
			name="period"
			label="기간"
			options={[6, 12, 24]}
			optionLabels={{ 6: "6개월", 12: "12개월", 24: "24개월" }}
			onChange={onChange}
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

	it("다른 값을 고르면 바뀐 조건 항목을 알림", () => {
		onChange.mockClear();
		renderPeriodGroup();

		fireEvent.click(screen.getByRole("combobox", { name: "기간" }));
		fireEvent.click(screen.getByRole("option", { name: "24개월" }));

		expect(onChange).toHaveBeenCalledWith({ period: 24 });
	});

	it("현재 값을 다시 고르면 알리지 않음", () => {
		onChange.mockClear();
		renderPeriodGroup();

		fireEvent.click(screen.getByRole("combobox", { name: "기간" }));
		fireEvent.click(screen.getByRole("option", { name: "12개월" }));

		expect(onChange).not.toHaveBeenCalled();
	});
});
