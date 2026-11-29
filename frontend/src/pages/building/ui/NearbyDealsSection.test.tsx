import {
	fireEvent,
	render,
	screen,
	waitFor,
	within,
} from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import type { NearbyDeal } from "@/entities/building/model/nearbyDeal";
import type { NearbyDealsResult } from "@/entities/building/model/nearbyDealsResult";
import NearbyDealsSection from "@/pages/building/ui/NearbyDealsSection";
import type { YearMonth } from "@/shared/lib/dates/yearMonth";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

vi.mock("next/navigation", () => ({ useRouter: () => ({ push: vi.fn() }) }));

vi.stubGlobal(
	"ResizeObserver",
	class {
		observe() {}
		unobserve() {}
		disconnect() {}
	},
);

const jeonse: NearbyDeal = {
	id: 1,
	type: "jeonse",
	buildingName: "한강빌라",
	month: { year: 2026, month: 7 },
	contract: "new",
	exclusiveArea: 40,
	amount: 24000,
	monthlyRent: null,
};
const condition = { period: 12, type: "jeonse" } as const;
const threeDeals = [jeonse, { ...jeonse, id: 2 }, { ...jeonse, id: 3 }];
const rentDealBaseMonth = { year: 2026, month: 9 };

function renderSection(
	layout: "mobile" | "desktop",
	result: NearbyDealsResult,
	baseMonth: Nullable<YearMonth> = rentDealBaseMonth,
) {
	render(
		<NearbyDealsSection
			layout={layout}
			buildingId="11440-망원동-12-3"
			condition={condition}
			result={result}
			rentDealBaseMonth={baseMonth}
		/>,
	);
}

describe("NearbyDealsSection", () => {
	it("거래가 있으면 건수 줄과 모바일 목록 항목과 확정일자 안내를 출력함", () => {
		renderSection("mobile", {
			deals: threeDeals,
			hasNext: false,
			totalCount: 3,
		});

		expect(screen.getByText("3건")).toBeTruthy();
		expect(screen.getByText("을 찾았어요", { exact: false })).toBeTruthy();
		expect(
			screen.getByText(/확정일자를 기준으로 수집한 거래예요/),
		).toBeTruthy();
		expect(screen.getByText("2026.09 기준")).toBeTruthy();
		expect(screen.getAllByRole("listitem")).toHaveLength(3);
		expect(screen.getAllByRole("note")).toHaveLength(1);
	});

	it("기준 월이 없으면 건수 줄에서 기준 월 글자만 출력하지 않음", () => {
		renderSection(
			"mobile",
			{ deals: threeDeals, hasNext: false, totalCount: 3 },
			null,
		);

		expect(screen.getByText("3건")).toBeTruthy();
		expect(screen.queryByText(/기준$/)).toBeNull();
	});

	it("거래가 기준보다 적으면 건수 줄 아래에 조건 확장 안내를 출력함", () => {
		renderSection("mobile", {
			deals: [jeonse, { ...jeonse, id: 2 }],
			hasNext: false,
			totalCount: 2,
		});

		const notes = screen.getAllByRole("note");

		expect(notes).toHaveLength(2);
		expect(within(notes[0]).getByText("조건에 맞는 거래 2건")).toBeTruthy();
		expect(within(notes[0]).getByText("기간을 넓혀 보세요")).toBeTruthy();
		expect(screen.getAllByRole("listitem")).toHaveLength(2);
	});

	it("건수 줄은 목록에 담긴 건수가 아니라 totalCount를 출력함", () => {
		renderSection("mobile", {
			deals: threeDeals,
			hasNext: true,
			totalCount: 35,
		});

		expect(screen.getByText("35건")).toBeTruthy();
		expect(screen.getAllByRole("listitem")).toHaveLength(3);
		expect(screen.getAllByRole("note")).toHaveLength(1);
	});

	it("거래가 있으면 데스크톱에서 머리 행과 거래 행을 가진 표를 출력함", () => {
		renderSection("desktop", {
			deals: threeDeals,
			hasNext: false,
			totalCount: 3,
		});

		const table = screen.getByRole("table", { name: "주변 전월세 거래" });

		expect(within(table).getAllByRole("columnheader")).toHaveLength(5);
		expect(within(table).getAllByRole("row")).toHaveLength(4);
	});

	it("거래가 0건이어도 건수 줄과 확정일자 안내를 출력하고 목록은 출력하지 않음", () => {
		renderSection("mobile", {
			deals: [],
			hasNext: false,
			totalCount: 0,
		});

		expect(screen.getByText("0건")).toBeTruthy();
		expect(screen.getAllByRole("note")).toHaveLength(2);
		expect(screen.getByText("조건에 맞는 거래가 없어요")).toBeTruthy();
		expect(screen.queryByRole("list")).toBeNull();
	});

	describe("더 보기", () => {
		afterEach(() => {
			vi.unstubAllGlobals();
		});

		it("hasNext가 true이면 더 보기 버튼을 출력함", () => {
			renderSection("mobile", {
				deals: threeDeals,
				hasNext: true,
				totalCount: 35,
			});

			expect(screen.getByRole("button", { name: "더 보기" })).toBeTruthy();
		});

		it("hasNext가 false이면 더 보기 버튼을 출력하지 않음", () => {
			renderSection("mobile", {
				deals: threeDeals,
				hasNext: false,
				totalCount: 3,
			});

			expect(screen.queryByRole("button", { name: "더 보기" })).toBeNull();
		});

		it("더 보기를 누르면 다음 페이지를 목록 끝에 붙이고 마지막 페이지이면 버튼을 지움", async () => {
			const fetchMock = vi.fn().mockResolvedValue(
				Response.json({
					deals: [{ ...jeonse, id: 4 }],
					hasNext: false,
					totalCount: 4,
				}),
			);
			vi.stubGlobal("fetch", fetchMock);
			renderSection("mobile", {
				deals: threeDeals,
				hasNext: true,
				totalCount: 4,
			});

			fireEvent.click(screen.getByRole("button", { name: "더 보기" }));

			await waitFor(() =>
				expect(screen.getAllByRole("listitem")).toHaveLength(4),
			);
			expect(fetchMock).toHaveBeenCalledWith(
				`/api/buildings/${encodeURIComponent("11440-망원동-12-3")}/nearby-deals?period=12&type=jeonse&page=1`,
			);
			expect(screen.queryByRole("button", { name: "더 보기" })).toBeNull();
		});

		it("불러오기가 실패하면 오류 문구와 다시 시도 버튼을 출력함", async () => {
			vi.stubGlobal("fetch", vi.fn().mockRejectedValue(new Error("network")));
			renderSection("mobile", {
				deals: threeDeals,
				hasNext: true,
				totalCount: 4,
			});

			fireEvent.click(screen.getByRole("button", { name: "더 보기" }));

			expect(await screen.findByRole("alert")).toBeTruthy();
			expect(screen.getAllByRole("listitem")).toHaveLength(3);
		});
	});
});
