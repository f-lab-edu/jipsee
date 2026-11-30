// @vitest-environment node
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { GET } from "./route";

function createRequest(query: string): Request {
	return new Request(`http://127.0.0.1:3000/api/buildings/search?${query}`);
}

describe("GET /api/buildings/search", () => {
	const fetchMock = vi.fn();
	const buildings = [
		{
			id: "11440-망원동-12-3",
			name: "망원빌라",
			lotAddress: "마포구 망원동 12-3",
			latestNewJeonseMonth: { year: 2026, month: 8 },
		},
	];

	beforeEach(() => {
		vi.stubEnv("API_URL", "http://backend.test/");
		fetchMock.mockReset();
		vi.stubGlobal("fetch", fetchMock);
	});

	afterEach(() => {
		vi.unstubAllEnvs();
		vi.unstubAllGlobals();
	});

	it("검색어가 2자 미만이면 400과 KEYWORD_TOO_SHORT를 반환함", async () => {
		const response = await GET(createRequest("keyword=망&page=0"));

		expect(response.status).toBe(400);
		expect(await response.json()).toEqual({ code: "KEYWORD_TOO_SHORT" });
	});

	it("검색어와 page를 백엔드에 전달하고 건물 목록과 hasNext를 반환함", async () => {
		fetchMock.mockResolvedValue(
			Response.json({ data: { buildings, hasNext: true } }),
		);

		const response = await GET(createRequest("keyword=망원동&page=1"));

		expect(response.status).toBe(200);
		expect(await response.json()).toEqual({ buildings, hasNext: true });
		expect(fetchMock.mock.calls[0][0]).toBe(
			`http://backend.test/buildings?keyword=${encodeURIComponent("망원동")}&page=1`,
		);
	});

	it("page가 없으면 0번 페이지를 요청함", async () => {
		fetchMock.mockResolvedValue(
			Response.json({ data: { buildings: [], hasNext: false } }),
		);

		await GET(createRequest("keyword=망원동"));

		expect(fetchMock.mock.calls[0][0]).toBe(
			`http://backend.test/buildings?keyword=${encodeURIComponent("망원동")}&page=0`,
		);
	});

	it("백엔드가 429이면 429와 RATE_LIMITED를 반환함", async () => {
		fetchMock.mockResolvedValue(new Response(null, { status: 429 }));

		const response = await GET(createRequest("keyword=망원동&page=0"));

		expect(response.status).toBe(429);
		expect(await response.json()).toEqual({ code: "RATE_LIMITED" });
	});

	it("백엔드 호출이 실패하면 502와 SEARCH_FAILED를 반환함", async () => {
		fetchMock.mockRejectedValue(new Error("network"));

		const response = await GET(createRequest("keyword=망원동&page=0"));

		expect(response.status).toBe(502);
		expect(await response.json()).toEqual({ code: "SEARCH_FAILED" });
	});
});
