import { fireEvent, render, screen } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { mixedDeals } from "@/features/filterDealHistory/lib/dealHistoryFixtures";
import DealHistoryContent from "@/pages/building/ui/DealHistoryContent";

const navigation = vi.hoisted(() => {
	const listeners = new Set<() => void>();
	let search = "";

	return {
		get: () => search,
		set: (next: string) => {
			search = next;

			for (const listener of listeners) {
				listener();
			}
		},
		subscribe: (listener: () => void) => {
			listeners.add(listener);

			return () => {
				listeners.delete(listener);
			};
		},
	};
});

vi.mock("next/navigation", async () => {
	const { useSyncExternalStore } = await import("react");

	return {
		useSearchParams: () =>
			new URLSearchParams(
				useSyncExternalStore(
					navigation.subscribe,
					navigation.get,
					navigation.get,
				),
			),
	};
});

const dates = ["2023.05", "2024.03", "2025.01", "2025.06"];

function renderContent(search = "") {
	navigation.set(search);
	render(<DealHistoryContent layout="desktop" deals={mixedDeals} />);
}

function openPanel() {
	fireEvent.click(screen.getByRole("button", { name: /^필터/ }));
}

function visibleDates() {
	return dates.filter((date) => screen.queryByText(date) !== null);
}

function toggleType(name: string) {
	fireEvent.click(screen.getByRole("checkbox", { name }));
}

describe("DealHistoryContent", () => {
	beforeEach(() => {
		vi.spyOn(window.history, "replaceState").mockImplementation(
			(_state, _title, url) => {
				navigation.set(
					new URL(String(url), "http://localhost").search.slice(1),
				);
			},
		);
	});

	afterEach(() => {
		vi.restoreAllMocks();
	});

	it("기본값이면 거래 전체를 그래프와 목록에 표시함", () => {
		renderContent();

		expect(visibleDates()).toEqual(dates);
		expect(screen.getByRole("img")).toBeTruthy();
	});

	it("구분 칩을 끄면 꺼진 유형의 거래가 목록에서 빠지고 켜면 다시 표시됨", () => {
		renderContent();
		openPanel();

		toggleType("전세");

		expect(visibleDates()).toEqual(["2023.05", "2025.01"]);

		toggleType("전세");

		expect(visibleDates()).toEqual(dates);
	});

	it("세 칩을 모두 끄면 그래프와 목록 자리에 조건에 맞는 거래가 없다는 안내를 표시함", () => {
		renderContent();
		openPanel();

		for (const name of ["매매", "전세", "월세"]) {
			toggleType(name);
		}

		expect(screen.getByText("조건에 맞는 거래가 없어요")).toBeTruthy();
		expect(visibleDates()).toEqual([]);
		expect(screen.queryByRole("img")).toBeNull();
	});

	it("월세 거래만 남으면 그래프와 범례는 표시하지 않고 목록만 표시함", () => {
		renderContent();
		openPanel();

		toggleType("매매");
		toggleType("전세");

		expect(visibleDates()).toEqual(["2025.01"]);
		expect(screen.queryByRole("img")).toBeNull();
		expect(
			document.querySelector('[data-area="deal-chart-legend-desktop"]'),
		).toBeNull();
	});

	it("초기화를 누르면 모든 항목이 기본값으로 돌아가고 거래 전체를 표시함", () => {
		renderContent();
		openPanel();
		toggleType("매매");
		toggleType("월세");

		expect(visibleDates()).toEqual(["2024.03", "2025.06"]);

		fireEvent.click(screen.getByRole("button", { name: "초기화" }));

		expect(visibleDates()).toEqual(dates);
		expect(screen.getByRole("button", { name: "필터" })).toBeTruthy();
	});

	it("필터를 바꾸면 기본값과 다른 항목만 주소에 쓰고 다른 쿼리 키는 유지함", () => {
		renderContent("period=6&type=wolse");
		openPanel();

		toggleType("월세");

		expect(window.history.replaceState).toHaveBeenLastCalledWith(
			window.history.state,
			"",
			"/?period=6&type=wolse&dealTypes=sale%2Cjeonse",
		);
	});

	it("주소의 필터 값대로 거래를 표시하고 버튼에 바뀐 항목 수를 표시함", () => {
		renderContent("dealTypes=jeonse,wolse&dealAreas=84&dealAmountMin=10000");

		expect(visibleDates()).toEqual(["2025.06"]);
		expect(screen.getByRole("button", { name: "필터 3" })).toBeTruthy();
	});

	it("주소의 잘못된 항목만 기본값으로 적용하고 나머지는 주소 값대로 적용함", () => {
		renderContent(
			"dealFrom=2010-01&dealTypes=sale,lease&dealAreas=100,84&dealAmountMin=abc&dealAmountMax=30000",
		);

		expect(visibleDates()).toEqual(["2025.01"]);
		expect(screen.getByRole("button", { name: "필터 2" })).toBeTruthy();
	});

	it("주소의 구분 값이 비어 있으면 세 칩 모두 꺼진 결과로 표시함", () => {
		renderContent("dealTypes=");

		expect(screen.getByText("조건에 맞는 거래가 없어요")).toBeTruthy();
	});
});
