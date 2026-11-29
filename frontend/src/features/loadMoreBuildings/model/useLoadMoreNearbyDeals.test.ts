import { act, renderHook } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { fetchNearbyDealsPage } from "@/entities/building/api/fetchNearbyDealsPage";
import type { NearbyDeal } from "@/entities/building/model/nearbyDeal";
import { useLoadMoreNearbyDeals } from "@/features/loadMoreBuildings/model/useLoadMoreNearbyDeals";

vi.mock("@/entities/building/api/fetchNearbyDealsPage", () => ({
	fetchNearbyDealsPage: vi.fn(),
}));

const fetchPage = vi.mocked(fetchNearbyDealsPage);
const buildingId = "11440-망원동-12-3";
const condition = { period: 12, type: "jeonse" } as const;

function createDeal(id: number): NearbyDeal {
	return {
		id,
		type: "jeonse",
		buildingName: `건물 ${id}`,
		month: { year: 2026, month: 7 },
		contract: "new",
		exclusiveArea: 40,
		amount: 24000,
		monthlyRent: null,
	};
}

function renderLoadMore(initialHasNext = true) {
	return renderHook(() =>
		useLoadMoreNearbyDeals({
			buildingId,
			condition,
			initialDeals: [createDeal(1), createDeal(2)],
			initialHasNext,
		}),
	);
}

describe("useLoadMoreNearbyDeals", () => {
	beforeEach(() => {
		fetchPage.mockReset();
	});

	it("처음에는 받은 거래를 그대로 두고 idle임", () => {
		const { result } = renderLoadMore();

		expect(result.current.deals).toHaveLength(2);
		expect(result.current.hasNext).toBe(true);
		expect(result.current.status).toBe("idle");
	});

	it("더 불러오면 1번 페이지를 요청해 목록 끝에 붙임", async () => {
		fetchPage.mockResolvedValue({
			deals: [createDeal(3), createDeal(4)],
			hasNext: true,
			totalCount: 40,
		});
		const { result } = renderLoadMore();

		await act(() => result.current.loadMore());

		expect(fetchPage).toHaveBeenCalledWith(buildingId, condition, 1);
		expect(result.current.deals.map((deal) => deal.id)).toEqual([1, 2, 3, 4]);
		expect(result.current.status).toBe("idle");
	});

	it("이미 있는 거래는 붙이지 않음", async () => {
		fetchPage.mockResolvedValue({
			deals: [createDeal(2), createDeal(3)],
			hasNext: false,
			totalCount: 3,
		});
		const { result } = renderLoadMore();

		await act(() => result.current.loadMore());

		expect(result.current.deals.map((deal) => deal.id)).toEqual([1, 2, 3]);
	});

	it("응답의 hasNext가 false이면 hasNext를 false로 바꿈", async () => {
		fetchPage.mockResolvedValue({
			deals: [createDeal(3)],
			hasNext: false,
			totalCount: 3,
		});
		const { result } = renderLoadMore();

		await act(() => result.current.loadMore());

		expect(result.current.hasNext).toBe(false);
	});

	it("연달아 더 불러오면 다음 페이지를 요청함", async () => {
		fetchPage
			.mockResolvedValueOnce({
				deals: [createDeal(3)],
				hasNext: true,
				totalCount: 4,
			})
			.mockResolvedValueOnce({
				deals: [createDeal(4)],
				hasNext: false,
				totalCount: 4,
			});
		const { result } = renderLoadMore();

		await act(() => result.current.loadMore());
		await act(() => result.current.loadMore());

		expect(fetchPage).toHaveBeenNthCalledWith(2, buildingId, condition, 2);
	});

	it("불러오는 중에 다시 부르면 요청하지 않음", async () => {
		fetchPage.mockReturnValue(new Promise(() => {}));
		const { result } = renderLoadMore();

		await act(async () => {
			void result.current.loadMore();
		});
		await act(async () => {
			void result.current.loadMore();
		});

		expect(result.current.status).toBe("loading");
		expect(fetchPage).toHaveBeenCalledTimes(1);
	});

	it("실패하면 error로 바꾸고 다시 부르면 같은 페이지를 요청함", async () => {
		fetchPage.mockRejectedValueOnce(new Error("실패"));
		fetchPage.mockResolvedValueOnce({
			deals: [createDeal(3)],
			hasNext: false,
			totalCount: 3,
		});
		const { result } = renderLoadMore();

		await act(() => result.current.loadMore());

		expect(result.current.status).toBe("error");
		expect(result.current.deals).toHaveLength(2);

		await act(() => result.current.loadMore());

		expect(fetchPage).toHaveBeenNthCalledWith(1, buildingId, condition, 1);
		expect(fetchPage).toHaveBeenNthCalledWith(2, buildingId, condition, 1);
		expect(result.current.status).toBe("idle");
		expect(result.current.deals).toHaveLength(3);
	});

	it("다음 페이지가 없으면 요청하지 않음", async () => {
		const { result } = renderLoadMore(false);

		await act(() => result.current.loadMore());

		expect(fetchPage).not.toHaveBeenCalled();
	});
});
