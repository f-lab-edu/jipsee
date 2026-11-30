import {
	fireEvent,
	render,
	screen,
	waitFor,
	within,
} from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import type { BuildingSummary } from "@/entities/building/model/buildingSummary";
import SearchResultList from "@/pages/search/ui/SearchResultList";

function createBuildings(from: number, to: number): BuildingSummary[] {
	return Array.from({ length: to - from + 1 }, (_, index) => ({
		id: `11440-망원동-${from + index}-1`,
		name: `건물 ${from + index}`,
		lotAddress: `마포구 망원동 ${from + index}-1`,
		latestNewJeonseMonth: null,
	}));
}

function renderList(hasNext = true) {
	render(
		<SearchResultList
			keyword="망원동"
			buildings={createBuildings(1, 20)}
			hasNext={hasNext}
		/>,
	);

	return within(screen.getByTestId("search-result-mobile"));
}

describe("SearchResultList 더 보기", () => {
	afterEach(() => {
		vi.unstubAllGlobals();
	});

	it("누르면 다음 20건을 목록 끝에 이어 붙이고 건수를 알리며 다음 페이지가 없으면 버튼이 사라짐", async () => {
		const fetchMock = vi.fn().mockResolvedValue(
			Response.json({
				buildings: createBuildings(21, 40),
				hasNext: false,
			}),
		);
		vi.stubGlobal("fetch", fetchMock);
		const list = renderList();

		fireEvent.click(list.getByRole("button", { name: "더 보기" }));

		await waitFor(() => expect(list.getAllByRole("listitem")).toHaveLength(40));
		expect(fetchMock).toHaveBeenCalledTimes(1);
		expect(fetchMock.mock.calls[0][0]).toBe(
			`/api/buildings/search?keyword=${encodeURIComponent("망원동")}&page=1`,
		);
		expect(list.getAllByRole("listitem")[20].textContent).toContain("건물 21");
		expect(screen.getByRole("status").textContent).toBe("20건을 더 불러왔어요");
		expect(list.queryByRole("button", { name: "더 보기" })).toBeNull();
	});

	it("이미 있는 건물은 건물 id로 걸러 한 번만 보이고 건수에서도 뺌", async () => {
		vi.stubGlobal(
			"fetch",
			vi.fn().mockResolvedValue(
				Response.json({
					buildings: createBuildings(2, 21),
					hasNext: true,
				}),
			),
		);
		const list = renderList();

		fireEvent.click(list.getByRole("button", { name: "더 보기" }));

		await waitFor(() => expect(list.getAllByRole("listitem")).toHaveLength(21));
		expect(list.getAllByText("건물 2")).toHaveLength(1);
		expect(screen.getByRole("status").textContent).toBe("1건을 더 불러왔어요");
	});

	it("불러오는 중에는 버튼이 불러오는 중으로 바뀌고 비활성화됨", async () => {
		let release: (response: Response) => void = () => {};
		const fetchMock = vi.fn().mockReturnValue(
			new Promise<Response>((resolve) => {
				release = resolve;
			}),
		);
		vi.stubGlobal("fetch", fetchMock);
		const list = renderList();

		fireEvent.click(list.getByRole("button", { name: "더 보기" }));

		const loading = await list.findByRole("button", { name: "불러오는 중" });
		expect(loading.hasAttribute("disabled")).toBe(true);
		expect(list.queryByRole("button", { name: "더 보기" })).toBeNull();

		fireEvent.click(loading);
		expect(fetchMock).toHaveBeenCalledTimes(1);

		release(
			Response.json({ buildings: createBuildings(21, 40), hasNext: false }),
		);
		await waitFor(() => expect(list.getAllByRole("listitem")).toHaveLength(40));
	});

	it("실패하면 오류 문구와 다시 시도가 나오고 목록은 그대로이며 다시 시도하면 같은 페이지가 붙음", async () => {
		const fetchMock = vi
			.fn()
			.mockResolvedValueOnce(new Response(null, { status: 500 }))
			.mockResolvedValueOnce(
				Response.json({ buildings: createBuildings(21, 40), hasNext: false }),
			);
		vi.stubGlobal("fetch", fetchMock);
		const list = renderList();

		fireEvent.click(list.getByRole("button", { name: "더 보기" }));

		const alert = await list.findByRole("alert");
		expect(within(alert).getByText("일시적인 오류가 발생했어요")).toBeTruthy();
		expect(list.getAllByRole("listitem")).toHaveLength(20);

		fireEvent.click(within(alert).getByRole("button", { name: "다시 시도" }));

		await waitFor(() => expect(list.getAllByRole("listitem")).toHaveLength(40));
		expect(fetchMock.mock.calls[1][0]).toBe(fetchMock.mock.calls[0][0]);
		expect(list.queryByRole("alert")).toBeNull();
	});

	it("다음 페이지가 없으면 더 보기 버튼이 없음", () => {
		const list = renderList(false);

		expect(list.queryByRole("button", { name: "더 보기" })).toBeNull();
	});
});
