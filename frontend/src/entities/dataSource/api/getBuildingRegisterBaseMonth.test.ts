import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { getBuildingRegisterBaseMonth } from "@/entities/dataSource/api/getBuildingRegisterBaseMonth";

describe("getBuildingRegisterBaseMonth", () => {
	const fetchMock = vi.fn();

	beforeEach(() => {
		vi.stubEnv("API_URL", "http://backend.test");
		fetchMock.mockReset();
		vi.stubGlobal("fetch", fetchMock);
	});

	afterEach(() => {
		vi.unstubAllEnvs();
		vi.unstubAllGlobals();
	});

	it("/data-sources 응답의 BUILDING_REGISTER 기준 월을 반환함", async () => {
		fetchMock.mockResolvedValue(
			Response.json({
				data: [
					{ source: "RENT_DEAL", baseMonth: { year: 2026, month: 11 } },
					{ source: "BUILDING_REGISTER", baseMonth: { year: 2026, month: 10 } },
				],
			}),
		);

		expect(await getBuildingRegisterBaseMonth()).toEqual({
			year: 2026,
			month: 10,
		});
	});

	it("응답에 BUILDING_REGISTER 행이 없으면 null을 반환함", async () => {
		fetchMock.mockResolvedValue(
			Response.json({
				data: [{ source: "RENT_DEAL", baseMonth: { year: 2026, month: 11 } }],
			}),
		);

		expect(await getBuildingRegisterBaseMonth()).toBeNull();
	});
});
