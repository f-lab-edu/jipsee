import {
	fireEvent,
	render,
	screen,
	waitFor,
	within,
} from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import type { NearbyDeal } from "@/entities/building/model/nearbyDeal";
import NearbyDealListMore from "@/pages/building/ui/NearbyDealListMore";

function createDeals(from: number, to: number): NearbyDeal[] {
	return Array.from({ length: to - from + 1 }, (_, index) => ({
		id: from + index,
		buildingId: `11440-망원동-${from + index + 100}-1`,
		type: "jeonse",
		buildingName: `건물 ${from + index}`,
		month: { year: 2026, month: 7 },
		contract: "new",
		exclusiveArea: 40,
		amount: 24000,
		monthlyRent: null,
	}));
}

function pageBody(deals: NearbyDeal[], hasNext: boolean) {
	return { deals, hasNext, totalCount: 45 };
}

function renderList() {
	render(
		<NearbyDealListMore
			layout="mobile"
			buildingId="11440-망원동-12-3"
			condition={{ period: 12, type: "jeonse" }}
			deals={createDeals(1, 20)}
			hasNext
		/>,
	);
}

describe("NearbyDealListMore", () => {
	afterEach(() => {
		vi.unstubAllGlobals();
	});

	it("더 보기를 누르면 같은 조건의 다음 20건을 목록 끝에 이어 붙임", async () => {
		const fetchMock = vi
			.fn()
			.mockResolvedValue(Response.json(pageBody(createDeals(21, 40), true)));
		vi.stubGlobal("fetch", fetchMock);
		renderList();

		fireEvent.click(screen.getByRole("button", { name: "더 보기" }));

		await waitFor(() =>
			expect(screen.getAllByRole("listitem")).toHaveLength(40),
		);
		expect(fetchMock.mock.calls[0][0]).toBe(
			`/api/buildings/${encodeURIComponent("11440-망원동-12-3")}/nearby-deals?period=12&type=jeonse&page=1`,
		);
		expect(screen.getAllByRole("listitem")[20].textContent).toContain(
			"건물 21",
		);
		expect(screen.getByRole("button", { name: "더 보기" })).toBeTruthy();
	});

	it("마지막 페이지를 받으면 더 보기 버튼이 사라짐", async () => {
		vi.stubGlobal(
			"fetch",
			vi
				.fn()
				.mockResolvedValue(Response.json(pageBody(createDeals(21, 25), false))),
		);
		renderList();

		fireEvent.click(screen.getByRole("button", { name: "더 보기" }));

		await waitFor(() =>
			expect(screen.getAllByRole("listitem")).toHaveLength(25),
		);
		expect(screen.queryByRole("button", { name: "더 보기" })).toBeNull();
	});

	it("이미 있는 거래는 유형과 id로 걸러 한 번만 보임", async () => {
		const duplicated = [...createDeals(20, 20), ...createDeals(21, 25)];
		vi.stubGlobal(
			"fetch",
			vi.fn().mockResolvedValue(Response.json(pageBody(duplicated, false))),
		);
		renderList();

		fireEvent.click(screen.getByRole("button", { name: "더 보기" }));

		await waitFor(() =>
			expect(screen.getAllByRole("listitem")).toHaveLength(25),
		);
		expect(screen.getAllByText("건물 20")).toHaveLength(1);
	});

	it("불러오는 중에는 버튼이 불러오는 중으로 바뀌고 비활성화됨", async () => {
		let release: (response: Response) => void = () => {};
		vi.stubGlobal(
			"fetch",
			vi.fn().mockReturnValue(
				new Promise<Response>((resolve) => {
					release = resolve;
				}),
			),
		);
		renderList();

		fireEvent.click(screen.getByRole("button", { name: "더 보기" }));

		const loading = await screen.findByRole("button", { name: "불러오는 중" });
		expect(loading.hasAttribute("disabled")).toBe(true);

		release(Response.json(pageBody(createDeals(21, 40), false)));
		await waitFor(() =>
			expect(screen.getAllByRole("listitem")).toHaveLength(40),
		);
	});

	it("실패하면 오류 문구와 다시 시도가 나오고 목록은 그대로이며 다시 시도하면 같은 페이지가 붙음", async () => {
		const fetchMock = vi
			.fn()
			.mockResolvedValueOnce(Response.json({}, { status: 502 }))
			.mockResolvedValueOnce(
				Response.json(pageBody(createDeals(21, 40), false)),
			);
		vi.stubGlobal("fetch", fetchMock);
		renderList();

		fireEvent.click(screen.getByRole("button", { name: "더 보기" }));

		const alert = await screen.findByRole("alert");
		expect(within(alert).getByText("일시적인 오류가 발생했어요")).toBeTruthy();
		expect(screen.getAllByRole("listitem")).toHaveLength(20);

		fireEvent.click(within(alert).getByRole("button", { name: "다시 시도" }));

		await waitFor(() =>
			expect(screen.getAllByRole("listitem")).toHaveLength(40),
		);
		expect(fetchMock.mock.calls[1][0]).toBe(fetchMock.mock.calls[0][0]);
	});
});
