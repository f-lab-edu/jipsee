// @vitest-environment node
import { afterEach, describe, expect, it, vi } from "vitest";
import { GET } from "./route";

const id = "11440-망원동-30-1";

function createRequest(query: string): Request {
	return new Request(
		`http://127.0.0.1:3000/api/buildings/${encodeURIComponent(id)}/nearby-deals?${query}`,
	);
}

function createContext(buildingId: string) {
	return { params: Promise.resolve({ id: encodeURIComponent(buildingId) }) };
}

describe("GET /api/buildings/[id]/nearby-deals", () => {
	afterEach(() => {
		vi.unstubAllEnvs();
		vi.unstubAllGlobals();
	});

	it("page 쿼리에 맞는 20건과 hasNext, totalCount를 반환함", async () => {
		const response = await GET(
			createRequest("period=12&type=jeonse&page=1"),
			createContext(id),
		);
		const body = await response.json();

		expect(response.status).toBe(200);
		expect(body.deals).toHaveLength(20);
		expect(body.deals[0].id).toBe(21);
		expect(body.hasNext).toBe(true);
		expect(body.totalCount).toBe(45);
	});

	it("page가 없으면 0번 페이지를 반환함", async () => {
		const response = await GET(
			createRequest("period=12&type=jeonse"),
			createContext(id),
		);
		const body = await response.json();

		expect(body.deals[0].id).toBe(1);
	});

	it("type 쿼리에 맞는 유형의 거래를 반환하고 마지막 페이지는 hasNext가 false임", async () => {
		const response = await GET(
			createRequest("period=12&type=wolse&page=1"),
			createContext(id),
		);
		const body = await response.json();

		expect(body.deals).toHaveLength(1);
		expect(body.deals[0].type).toBe("wolse");
		expect(body.hasNext).toBe(false);
		expect(body.totalCount).toBe(21);
	});

	it("조회가 실패하면 502와 NEARBY_DEALS_FAILED를 반환함", async () => {
		vi.stubEnv("API_URL", "http://backend.test/");
		vi.stubGlobal("fetch", vi.fn().mockRejectedValue(new Error("network")));

		const response = await GET(
			createRequest("period=12&type=jeonse&page=1"),
			createContext(id),
		);

		expect(response.status).toBe(502);
		expect(await response.json()).toEqual({ code: "NEARBY_DEALS_FAILED" });
	});
});
