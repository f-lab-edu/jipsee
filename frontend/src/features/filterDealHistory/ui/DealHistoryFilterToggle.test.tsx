import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { mixedDeals } from "@/features/filterDealHistory/lib/dealHistoryFixtures";
import { toDealHistoryFilterDefaults } from "@/features/filterDealHistory/lib/toDealHistoryFilterDefaults";
import { toDealHistoryFilterOptions } from "@/features/filterDealHistory/lib/toDealHistoryFilterOptions";
import type { DealHistoryFilter } from "@/features/filterDealHistory/model/dealHistoryFilter";
import DealHistoryFilterToggle from "@/features/filterDealHistory/ui/DealHistoryFilterToggle";
import type { ResponsiveVariant } from "@/shared/model/responsiveVariant";

const defaults = toDealHistoryFilterDefaults(mixedDeals);
const options = toDealHistoryFilterOptions(mixedDeals);

function renderToggle(
	layout: ResponsiveVariant,
	filter: DealHistoryFilter = defaults,
) {
	const onChange = vi.fn();
	const onReset = vi.fn();

	render(
		<DealHistoryFilterToggle
			layout={layout}
			filter={filter}
			defaults={defaults}
			years={options.years}
			areas={options.areas}
			onChange={onChange}
			onReset={onReset}
		/>,
	);

	return { onChange, onReset };
}

describe("DealHistoryFilterToggle", () => {
	it("모든 항목이 기본값이면 버튼에 필터만 표시함", () => {
		renderToggle("desktop");

		expect(screen.getByRole("button", { name: "필터" })).toBeTruthy();
	});

	it("기간과 금액을 기본값과 다르게 바꾸면 패널을 접은 상태와 펼친 상태 모두 버튼에 필터 2를 표시함", () => {
		renderToggle("desktop", {
			...defaults,
			from: { year: 2024, month: 1 },
			amountMin: 1000,
		});

		expect(screen.getByRole("button", { name: "필터 2" })).toBeTruthy();

		fireEvent.click(screen.getByRole("button", { name: "필터 2" }));

		expect(screen.getByRole("button", { name: "필터 2" })).toBeTruthy();
	});

	it("데스크톱은 버튼을 누르면 기간, 구분, 면적, 금액 항목과 초기화 버튼이 펼쳐지고 다시 누르면 접힘", () => {
		renderToggle("desktop");

		expect(
			screen
				.getByRole("button", { name: "필터" })
				.getAttribute("aria-expanded"),
		).toBe("false");

		fireEvent.click(screen.getByRole("button", { name: "필터" }));

		expect(
			screen
				.getByRole("button", { name: "필터" })
				.getAttribute("aria-expanded"),
		).toBe("true");
		for (const label of ["기간", "구분", "면적", "금액"]) {
			expect(screen.getByRole("group", { name: label })).toBeTruthy();
		}
		expect(screen.getByRole("button", { name: "초기화" })).toBeTruthy();

		fireEvent.click(screen.getByRole("button", { name: "필터" }));

		expect(
			screen
				.getByRole("button", { name: "필터" })
				.getAttribute("aria-expanded"),
		).toBe("false");
	});

	it("모바일은 버튼을 누르면 제목이 필터인 바텀시트가 열림", () => {
		renderToggle("mobile");

		expect(screen.queryByRole("dialog")).toBeNull();

		fireEvent.click(screen.getByRole("button", { name: "필터" }));

		expect(screen.getByRole("dialog", { name: "필터" })).toBeTruthy();
		expect(screen.getByRole("button", { name: "초기화" })).toBeTruthy();
	});

	it("구분 칩을 끄면 꺼진 유형을 뺀 필터로 값 변경을 알림", () => {
		const { onChange } = renderToggle("desktop");

		fireEvent.click(screen.getByRole("button", { name: "필터" }));
		fireEvent.click(screen.getByRole("checkbox", { name: "전세" }));

		expect(onChange).toHaveBeenCalledWith({
			...defaults,
			types: ["sale", "wolse"],
		});
	});

	it("시작 년을 종료 년월보다 늦게 고르면 종료 년월을 시작 년월과 같게 맞춰 알림", () => {
		const { onChange } = renderToggle("desktop", {
			...defaults,
			to: { year: 2024, month: 1 },
		});

		fireEvent.click(screen.getByRole("button", { name: "필터 1" }));
		fireEvent.click(screen.getAllByRole("combobox", { name: "기간" })[0]);
		fireEvent.click(screen.getAllByRole("option", { name: "2025년" })[0]);

		expect(onChange).toHaveBeenCalledWith({
			...defaults,
			from: { year: 2025, month: 5 },
			to: { year: 2025, month: 5 },
		});
	});

	it("면적 드롭다운 항목은 전체와 이 건물 거래의 전용면적임", () => {
		renderToggle("desktop");

		fireEvent.click(screen.getByRole("button", { name: "필터" }));
		fireEvent.click(screen.getByRole("combobox", { name: "면적" }));

		expect(screen.getByRole("option", { name: "전체" })).toBeTruthy();
		expect(screen.getByRole("option", { name: "59.8㎡" })).toBeTruthy();
		expect(screen.getByRole("option", { name: "84㎡" })).toBeTruthy();
		expect(screen.queryByRole("option", { name: "60㎡" })).toBeNull();
	});

	it("금액 칸에 숫자가 아닌 문자와 하이픈을 입력하면 입력되지 않음", () => {
		renderToggle("desktop");

		fireEvent.click(screen.getByRole("button", { name: "필터" }));
		const input = screen.getByPlaceholderText("최소") as HTMLInputElement;
		fireEvent.change(input, { target: { value: "-1a2" } });

		expect(input.value).toBe("12");
	});

	it("금액 칸을 벗어나면 입력한 숫자로 값 변경을 알리고 입력 전에는 알리지 않음", () => {
		const { onChange } = renderToggle("desktop");

		fireEvent.click(screen.getByRole("button", { name: "필터" }));
		const input = screen.getByPlaceholderText("최대");
		fireEvent.change(input, { target: { value: "30000" } });

		expect(onChange).not.toHaveBeenCalled();

		fireEvent.blur(input);

		expect(onChange).toHaveBeenCalledWith({ ...defaults, amountMax: 30000 });
	});

	it("최소를 최대보다 크게 넣고 칸을 벗어나면 최대를 최소와 같게 맞춰 알림", () => {
		const { onChange } = renderToggle("desktop", {
			...defaults,
			amountMax: 1000,
		});

		fireEvent.click(screen.getByRole("button", { name: "필터 1" }));
		const input = screen.getByPlaceholderText("최소");
		fireEvent.change(input, { target: { value: "5000" } });
		fireEvent.blur(input);

		expect(onChange).toHaveBeenCalledWith({
			...defaults,
			amountMin: 5000,
			amountMax: 5000,
		});
	});

	it("최대를 최소보다 작게 넣고 칸을 벗어나면 최소를 최대와 같게 맞춰 알림", () => {
		const { onChange } = renderToggle("desktop", {
			...defaults,
			amountMin: 5000,
		});

		fireEvent.click(screen.getByRole("button", { name: "필터 1" }));
		const input = screen.getByPlaceholderText("최대");
		fireEvent.change(input, { target: { value: "1000" } });
		fireEvent.blur(input);

		expect(onChange).toHaveBeenCalledWith({
			...defaults,
			amountMin: 1000,
			amountMax: 1000,
		});
	});

	it("모바일에서 금액을 입력하고 칸을 벗어나지 않은 채 바텀시트를 닫아도 입력한 금액을 적용함", () => {
		const { onChange } = renderToggle("mobile");

		fireEvent.click(screen.getByRole("button", { name: "필터" }));
		fireEvent.change(screen.getByPlaceholderText("최소"), {
			target: { value: "2000" },
		});
		fireEvent.keyDown(screen.getByRole("dialog", { name: "필터" }), {
			key: "Escape",
		});

		expect(onChange).toHaveBeenCalledWith({ ...defaults, amountMin: 2000 });
	});

	it("초기화를 누르면 초기화를 알림", () => {
		const { onReset } = renderToggle("desktop", {
			...defaults,
			types: ["sale"],
		});

		fireEvent.click(screen.getByRole("button", { name: "필터 1" }));
		fireEvent.click(screen.getByRole("button", { name: "초기화" }));

		expect(onReset).toHaveBeenCalledTimes(1);
	});
});
