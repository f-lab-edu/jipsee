// @vitest-environment node
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { getSession } from "@/entities/session/api/getSession";

const phase2 = vi.hoisted(() => ({ enabled: true }));
const fetchSessionFromBackend = vi.hoisted(() => vi.fn());
const readSessionMock = vi.hoisted(() => vi.fn());

vi.mock("next/server", () => ({ connection: async () => {} }));
vi.mock("@/shared/config/phase2Routes", () => ({
	get phase2RoutesEnabled() {
		return phase2.enabled;
	},
}));
vi.mock("@/entities/session/api/fetchSessionFromBackend", () => ({
	fetchSessionFromBackend,
}));
vi.mock("@/entities/session/api/readSessionMock", () => ({ readSessionMock }));

describe("getSession", () => {
	beforeEach(() => {
		vi.stubEnv("API_URL", "http://backend:8080");
		phase2.enabled = true;
	});

	afterEach(() => {
		vi.unstubAllEnvs();
		fetchSessionFromBackend.mockReset();
		readSessionMock.mockReset();
	});

	it("2단계 화면이 켜져 있고 API_URL이 있으면 백엔드에서 조회함", async () => {
		await getSession();

		expect(fetchSessionFromBackend).toHaveBeenCalledOnce();
		expect(readSessionMock).not.toHaveBeenCalled();
	});

	it.each([
		["2단계 화면이 꺼져 있으면", false, "http://backend:8080"],
		["API_URL이 없으면", true, ""],
	])("%s 목업을 사용함", async (_label, enabled, apiUrl) => {
		phase2.enabled = enabled;
		vi.stubEnv("API_URL", apiUrl);

		await getSession();

		expect(readSessionMock).toHaveBeenCalledOnce();
		expect(fetchSessionFromBackend).not.toHaveBeenCalled();
	});
});
