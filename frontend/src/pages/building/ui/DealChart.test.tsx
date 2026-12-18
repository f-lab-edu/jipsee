import { fireEvent, render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import type { BuildingDeal } from "@/entities/building/model/buildingDeal";
import DealChart from "@/pages/building/ui/DealChart";

const chart = vi.hoisted(() => ({
	setOption: vi.fn(),
	resize: vi.fn(),
	dispose: vi.fn(),
	dispatchAction: vi.fn(),
}));

vi.mock("echarts/core", () => ({
	init: vi.fn(() => chart),
	use: vi.fn(),
}));

class ImmediateResizeObserver {
	constructor(private callback: ResizeObserverCallback) {}
	observe() {
		this.callback(
			[{ contentRect: { width: 300 } } as ResizeObserverEntry],
			this as unknown as ResizeObserver,
		);
	}
	disconnect() {}
}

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
const wolse: BuildingDeal = {
	...jeonse,
	id: "wolse-2",
	type: "wolse",
	amount: 3000,
	monthlyRent: 50,
};
const range = { from: { year: 2026, month: 8 }, to: { year: 2026, month: 8 } };

beforeEach(() => {
	vi.clearAllMocks();
	vi.stubGlobal("ResizeObserver", ImmediateResizeObserver);
});

describe("DealChart", () => {
	it("월세 거래만 있으면 그래프를 출력하지 않음", () => {
		render(
			<DealChart layout="mobile" deals={[wolse]} {...range} zoomResetKey="" />,
		);

		expect(screen.queryByRole("img")).toBeNull();
		expect(chart.setOption).not.toHaveBeenCalled();
	});

	it("전세 거래가 있으면 읽기 문구가 있는 그래프를 하나 출력함", () => {
		render(
			<DealChart
				layout="mobile"
				deals={[jeonse, wolse]}
				{...range}
				zoomResetKey=""
			/>,
		);

		expect(screen.getAllByRole("img")).toHaveLength(1);
		expect(screen.getByRole("img").getAttribute("aria-label")).toBe(
			"거래 금액 점 그래프, 전세 1건, 매매 0건",
		);
	});

	it("전세 거래만 그래프 데이터로 넘기고 월세는 넘기지 않음", () => {
		render(
			<DealChart
				layout="mobile"
				deals={[jeonse, wolse]}
				{...range}
				zoomResetKey=""
			/>,
		);

		const option = chart.setOption.mock.calls[0][0] as {
			series: { type: string; data: unknown[] }[];
		};
		expect(option.series.map(({ type }) => type)).toEqual(["line", "scatter"]);
		expect(option.series[1].data).toHaveLength(1);
	});

	it("그래프 위의 휠 이벤트를 그래프 안쪽으로 전달하지 않아 페이지 스크롤을 막지 않음", () => {
		render(
			<DealChart layout="mobile" deals={[jeonse]} {...range} zoomResetKey="" />,
		);
		const inner = document.createElement("canvas");
		screen.getByRole("img").appendChild(inner);
		const received = vi.fn();
		inner.addEventListener("wheel", received);

		fireEvent.wheel(inner);

		expect(received).not.toHaveBeenCalled();
	});
});
