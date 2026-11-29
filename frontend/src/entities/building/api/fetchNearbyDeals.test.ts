import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { fetchNearbyDeals } from "@/entities/building/api/fetchNearbyDeals";
import { nearbyDealsOptions } from "@/entities/building/config/nearbyDealsOptions";

const condition = nearbyDealsOptions.defaultCondition;
const id = "11440-망원동-12-3";

describe("fetchNearbyDeals", () => {
	const fetchMock = vi.fn();

	beforeEach(() => {
		vi.stubEnv("API_URL", "http://backend.test/");
		fetchMock.mockReset();
		vi.stubGlobal("fetch", fetchMock);
	});

	afterEach(() => {
		vi.unstubAllEnvs();
		vi.unstubAllGlobals();
	});

	it("2xx이면 data 필드를 반환함", async () => {
		const data = { deals: [], hasNext: true, totalCount: 21 };
		fetchMock.mockResolvedValue(Response.json({ data }));

		expect(await fetchNearbyDeals(id, condition, 1)).toEqual(data);
	});

	it.each([400, 404, 429, 500])("%s 응답이면 오류를 던짐", async (status) => {
		fetchMock.mockResolvedValue(Response.json({}, { status }));

		await expect(fetchNearbyDeals(id, condition, 0)).rejects.toThrow();
	});

	it("호출에 실패하면 오류를 던짐", async () => {
		fetchMock.mockRejectedValue(new Error("network"));

		await expect(fetchNearbyDeals(id, condition, 0)).rejects.toThrow();
	});
});
