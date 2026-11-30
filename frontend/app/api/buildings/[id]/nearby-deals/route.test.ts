// @vitest-environment node
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { GET } from "./route";

const id = "11440-망원동-30-1";
const backendPath = `http://backend.test/buildings/${encodeURIComponent(id)}/nearby-deals`;

function createRequest(query: string): Request {
	return new Request(
		`http://127.0.0.1:3000/api/buildings/${encodeURIComponent(id)}/nearby-deals?${query}`,
	);
}

function createContext(buildingId: string) {
	return { params: Promise.resolve({ id: encodeURIComponent(buildingId) }) };
}

describe("GET /api/buildings/[id]/nearby-deals", () => {
	const fetchMock = vi.fn();
	const data = {
		deals: [
			{
				id: 21,
				type: "wolse",
				buildingName: "한강빌라",
				month: { year: 2026, month: 7 },
				contract: "new",
				exclusiveArea: 40,
				amount: 1000,
				monthlyRent: 60,
			},
		],
		hasNext: true,
		totalCount: 45,
	};

	beforeEach(() => {
		vi.stubEnv("API_URL", "http://backend.test/");
		fetchMock.mockReset();
		vi.stubGlobal("fetch", fetchMock);
	});

	afterEach(() => {
		vi.unstubAllEnvs();
		vi.unstubAllGlobals();
	});

	it("쿼리의 기간, 유형, 페이지로 백엔드를 조회하고 거래 목록과 hasNext, totalCount를 반환함", async () => {
		fetchMock.mockResolvedValue(Response.json({ data }));

		const response = await GET(
			createRequest("period=24&type=wolse&page=1"),
			createContext(id),
		);

		expect(response.status).toBe(200);
		expect(await response.json()).toEqual(data);
		expect(fetchMock.mock.calls[0][0]).toBe(
			`${backendPath}?period=24&type=wolse&page=1`,
		);
	});

	it("page가 없으면 0번 페이지를 요청함", async () => {
		fetchMock.mockResolvedValue(Response.json({ data }));

		await GET(createRequest("period=12&type=jeonse"), createContext(id));

		expect(fetchMock.mock.calls[0][0]).toBe(
			`${backendPath}?period=12&type=jeonse&page=0`,
		);
	});

	it("허용 값이 아닌 기간과 유형은 항목마다 기본값 12개월, 전세로 요청함", async () => {
		fetchMock.mockResolvedValue(Response.json({ data }));

		await GET(createRequest("period=7&type=wolse&page=2"), createContext(id));
		await GET(createRequest("period=6&type=etc&page=2"), createContext(id));

		expect(fetchMock.mock.calls[0][0]).toBe(
			`${backendPath}?period=12&type=wolse&page=2`,
		);
		expect(fetchMock.mock.calls[1][0]).toBe(
			`${backendPath}?period=6&type=jeonse&page=2`,
		);
	});

	it.each([429, 500])(
		"백엔드가 %s이면 502와 NEARBY_DEALS_FAILED를 반환함",
		async (status) => {
			fetchMock.mockResolvedValue(Response.json({}, { status }));

			const response = await GET(
				createRequest("period=12&type=jeonse&page=1"),
				createContext(id),
			);

			expect(response.status).toBe(502);
			expect(await response.json()).toEqual({ code: "NEARBY_DEALS_FAILED" });
		},
	);

	it("백엔드 호출이 실패하면 502와 NEARBY_DEALS_FAILED를 반환함", async () => {
		fetchMock.mockRejectedValue(new Error("network"));

		const response = await GET(
			createRequest("period=12&type=jeonse&page=1"),
			createContext(id),
		);

		expect(response.status).toBe(502);
		expect(await response.json()).toEqual({ code: "NEARBY_DEALS_FAILED" });
	});
});
