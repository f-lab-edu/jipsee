import { fireEvent, render, screen, within } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import type { NearbyDeal } from "@/entities/building/model/nearbyDeal";
import type { NearbyDealsLookupResult } from "@/entities/building/model/nearbyDealsLookupResult";
import {
	type NearbyDealsInPlaceActions,
	NearbyDealsInPlaceContext,
} from "@/pages/building/model/nearbyDealsInPlaceContext";
import NearbyDealsSection from "@/pages/building/ui/NearbyDealsSection";
import type { YearMonth } from "@/shared/lib/dates/yearMonth";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

const router = vi.hoisted(() => ({ push: vi.fn(), refresh: vi.fn() }));

vi.mock("next/navigation", () => ({
	useRouter: () => router,
	useSearchParams: () => new URLSearchParams(),
}));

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
	buildingId: "11440-망원동-20-1",
	type: "jeonse",
	buildingName: "한강빌라",
	month: { year: 2026, month: 7 },
	contract: "new",
	exclusiveArea: 40,
	amount: 24000,
	monthlyRent: null,
};
const wolse: NearbyDeal = {
	...jeonse,
	id: 5,
	type: "wolse",
	buildingName: "달빛빌라",
	amount: 1000,
	monthlyRent: 60,
};
const condition = { period: 12, type: "jeonse" } as const;
const threeDeals = [jeonse, { ...jeonse, id: 2 }, { ...jeonse, id: 3 }];

function found(
	deals: NearbyDeal[],
	totalCount: number,
	hasNext = false,
): NearbyDealsLookupResult {
	return { kind: "found", deals, hasNext, totalCount };
}

const actions = vi.hoisted(() => ({ change: vi.fn(), retry: undefined }));

function renderSection(
	layout: "mobile" | "desktop",
	result: NearbyDealsLookupResult,
	baseMonth: Nullable<YearMonth> = { year: 2026, month: 9 },
	contextActions: NearbyDealsInPlaceActions = actions,
	restoring = false,
) {
	render(
		<NearbyDealsInPlaceContext.Provider value={contextActions}>
			<NearbyDealsSection
				layout={layout}
				buildingId="11440-망원동-12-3"
				condition={condition}
				resultCondition={condition}
				restoring={restoring}
				result={result}
				rentDealBaseMonth={baseMonth}
			/>
		</NearbyDealsInPlaceContext.Provider>,
	);
}

const confirmedDateNotice =
	"확정일자를 기준으로 수집한 거래예요. 최근 1~2개월 거래는 일부 빠져 있을 수 있어요";
const areaFixedNotice = "이 건물 거래 면적 ±10㎡로 고정돼요";

describe("NearbyDealsSection", () => {
	it("restoring이면 필터 아래에 거래 대신 스켈레톤만 출력함", () => {
		renderSection("mobile", found(threeDeals, 3), undefined, undefined, true);

		expect(screen.getByRole("combobox", { name: "기간" })).toBeTruthy();
		expect(screen.getByTestId("result-skeleton")).toBeTruthy();
		expect(screen.queryByText("한강빌라")).toBeNull();
		expect(screen.queryByText("3건")).toBeNull();
	});

	it("거래가 있으면 건수와 실거래 기준 월, 거래 목록을 출력하고 확정일자 안내와 면적 고정 안내는 출력하지 않음", () => {
		renderSection("mobile", found(threeDeals, 3));

		expect(
			screen.getByRole("heading", { name: "주변 전월세 거래" }),
		).toBeTruthy();
		expect(screen.getByText("3건")).toBeTruthy();
		expect(screen.getByText("을 찾았어요", { exact: false })).toBeTruthy();
		expect(screen.getByText("2026.09 기준")).toBeTruthy();
		expect(screen.getAllByText("한강빌라")).toHaveLength(3);
		expect(screen.getAllByText("2억 4,000만원")).toHaveLength(3);
		expect(screen.queryByText(confirmedDateNotice)).toBeNull();
		expect(screen.queryByText(areaFixedNotice)).toBeNull();
		expect(screen.queryByText("기간을 넓혀 보세요")).toBeNull();
	});

	it("월세 거래에는 보증금과 월세를 출력함", () => {
		renderSection("mobile", found([wolse], 5));

		const item = screen.getByText("달빛빌라").closest("li");

		expect(item?.textContent).toContain("보증금");
		expect(item?.textContent).toContain("1,000만원");
		expect(item?.textContent).toContain("60만원");
	});

	it("기준 월이 없으면 기준 월 글자를 출력하지 않음", () => {
		renderSection("mobile", found(threeDeals, 3), null);

		expect(screen.getByText("3건")).toBeTruthy();
		expect(screen.queryByText(/기준$/)).toBeNull();
	});

	it("거래가 3건 미만이면 건수와 기간을 넓혀 보라는 안내를 함께 출력함", () => {
		renderSection("mobile", found([jeonse, { ...jeonse, id: 2 }], 2));

		const notice = screen
			.getByText("조건에 맞는 거래 2건")
			.closest("[role=note]");

		expect(notice).toBeTruthy();
		expect(
			within(notice as HTMLElement).getByText("기간을 넓혀 보세요"),
		).toBeTruthy();
	});

	it("건수는 목록에 담긴 거래 수가 아니라 조건에 맞는 전체 건수를 출력함", () => {
		renderSection("mobile", found(threeDeals, 35, true));

		expect(screen.getByText("35건")).toBeTruthy();
		expect(screen.getAllByText("한강빌라")).toHaveLength(3);
		expect(screen.queryByText("기간을 넓혀 보세요")).toBeNull();
	});

	it.each(["mobile", "desktop"] as const)(
		"%s에서 현재 건물의 거래 행은 링크가 없고 다른 건물의 거래 행은 그 건물 상세로 가는 링크가 있음",
		(layout) => {
			const own = {
				...jeonse,
				id: 2,
				buildingId: "11440-망원동-12-3",
				buildingName: "망원빌라",
			};
			renderSection(layout, found([own, jeonse], 2));

			expect(screen.queryByRole("link", { name: "망원빌라" })).toBeNull();
			expect(screen.getByText("망원빌라")).toBeTruthy();
			expect(
				screen.getByRole("link", { name: "한강빌라" }).getAttribute("href"),
			).toBe(`/buildings/${encodeURIComponent("11440-망원동-20-1")}`);
		},
	);

	it("데스크톱은 거래를 표로 출력함", () => {
		renderSection("desktop", found(threeDeals, 3));

		const table = screen.getByRole("table", { name: "주변 전월세 거래" });

		expect(within(table).getAllByText("한강빌라")).toHaveLength(3);
		expect(within(table).getAllByText("2억 4,000만원")).toHaveLength(3);
	});

	it("거래가 0건이면 없다는 안내 제목을 출력하고 거래와 확정일자 안내는 출력하지 않음", () => {
		renderSection("mobile", found([], 0));

		expect(screen.getByText("0건")).toBeTruthy();
		expect(screen.getByText("조건에 맞는 거래가 없어요")).toBeTruthy();
		expect(screen.getByText("기간을 넓혀 보세요")).toBeTruthy();
		expect(screen.queryByText(confirmedDateNotice)).toBeNull();
		expect(screen.queryByText("한강빌라")).toBeNull();
	});

	describe("더 보기", () => {
		it("다음 페이지가 있으면 더 보기 버튼을 출력함", () => {
			renderSection("mobile", found(threeDeals, 35, true));

			expect(screen.getByRole("button", { name: "더 보기" })).toBeTruthy();
		});

		it("다음 페이지가 없으면 더 보기 버튼을 출력하지 않음", () => {
			renderSection("mobile", found(threeDeals, 3));

			expect(screen.queryByRole("button", { name: "더 보기" })).toBeNull();
		});
	});

	describe("주변 거래 조회가 실패하면", () => {
		beforeEach(() => {
			router.refresh.mockReset();
		});

		afterEach(() => {
			vi.clearAllMocks();
		});

		it.each(["mobile", "desktop"] as const)(
			"%s에서 건수, 목록, 확정일자 안내 대신 오류 문구와 다시 시도 버튼을 출력하고 제목과 조건은 남김",
			(layout) => {
				renderSection(layout, { kind: "failed" });

				expect(
					within(screen.getByRole("alert")).getByText(
						"일시적인 오류가 발생했어요",
					),
				).toBeTruthy();
				expect(screen.getByRole("button", { name: "다시 시도" })).toBeTruthy();
				expect(
					screen.getByRole("heading", { name: "주변 전월세 거래" }),
				).toBeTruthy();
				expect(screen.getByRole("combobox", { name: "기간" })).toBeTruthy();
				expect(screen.getByRole("combobox", { name: "유형" })).toBeTruthy();
				expect(screen.queryByText(/을 찾았어요/)).toBeNull();
				expect(screen.queryByText("조건에 맞는 거래가 없어요")).toBeNull();
				expect(screen.queryByText(confirmedDateNotice)).toBeNull();
				expect(screen.queryByRole("button", { name: "더 보기" })).toBeNull();
			},
		);

		it("다시 시도를 누르면 서버 데이터를 다시 요청함", () => {
			renderSection("mobile", { kind: "failed" });

			fireEvent.click(screen.getByRole("button", { name: "다시 시도" }));

			expect(router.refresh).toHaveBeenCalled();
		});

		it("제자리 조회의 다시 시도가 있으면 서버 데이터를 요청하지 않고 그 함수만 호출함", () => {
			const retry = vi.fn();
			renderSection("mobile", { kind: "failed" }, undefined, {
				change: vi.fn(),
				retry,
			});

			fireEvent.click(screen.getByRole("button", { name: "다시 시도" }));

			expect(retry).toHaveBeenCalledTimes(1);
			expect(router.refresh).not.toHaveBeenCalled();
		});
	});

	describe("요청이 많아 조회가 거절되면", () => {
		it.each(["mobile", "desktop"] as const)(
			"%s에서 목록 대신 요청 제한 문구와 다시 시도만 출력하고 제목과 조건은 남김",
			(layout) => {
				renderSection(layout, { kind: "tooManyRequests" });

				expect(
					within(screen.getByRole("alert")).getByText(
						"요청이 많아요. 잠시 후 다시 시도해 주세요",
						{ exact: false },
					),
				).toBeTruthy();
				expect(screen.getByRole("button", { name: "다시 시도" })).toBeTruthy();
				expect(screen.queryByRole("link", { name: "홈으로 가기" })).toBeNull();
				expect(
					screen.getByRole("heading", { name: "주변 전월세 거래" }),
				).toBeTruthy();
				expect(screen.getByRole("combobox", { name: "기간" })).toBeTruthy();
				expect(screen.queryByText(/을 찾았어요/)).toBeNull();
			},
		);

		it("다시 시도를 누르면 같은 조건의 조회를 다시 요청하는 함수를 호출함", () => {
			const retry = vi.fn();
			renderSection("mobile", { kind: "tooManyRequests" }, undefined, {
				change: vi.fn(),
				retry,
			});

			fireEvent.click(screen.getByRole("button", { name: "다시 시도" }));

			expect(retry).toHaveBeenCalledTimes(1);
		});
	});

	it("필터를 바꾸면 바뀐 조건 항목을 컨텍스트의 change로 알림", () => {
		const change = vi.fn();
		renderSection("mobile", found(threeDeals, 3), undefined, {
			change,
			retry: undefined,
		});

		fireEvent.click(screen.getAllByRole("combobox", { name: "기간" })[0]);
		fireEvent.click(screen.getByRole("option", { name: "24개월" }));

		expect(change).toHaveBeenCalledWith({ period: 24 });
	});
});
