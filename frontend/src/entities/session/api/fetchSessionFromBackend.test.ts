// @vitest-environment node
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { fetchSessionFromBackend } from "@/entities/session/api/fetchSessionFromBackend";

const requestCookie = vi.hoisted(() => ({ value: "" }));

vi.mock("next/headers", () => ({
	cookies: async () => ({
		has: (name: string) => requestCookie.value.startsWith(`${name}=`),
	}),
	headers: async () => new Headers({ cookie: requestCookie.value }),
}));

describe("fetchSessionFromBackend", () => {
	const fetchMock = vi.fn();

	beforeEach(() => {
		vi.stubEnv("API_URL", "http://backend:8080");
		vi.stubGlobal("fetch", fetchMock);
		requestCookie.value = "SESSION=abc";
	});

	afterEach(() => {
		vi.unstubAllEnvs();
		vi.unstubAllGlobals();
		fetchMock.mockReset();
	});

	it("SESSION 쿠키가 없으면 백엔드를 호출하지 않고 null을 반환함", async () => {
		requestCookie.value = "";

		expect(await fetchSessionFromBackend()).toBeNull();
		expect(fetchMock).not.toHaveBeenCalled();
	});

	it("쿠키를 실어 조회하고 200이면 provider를 가진 세션을 반환함", async () => {
		fetchMock.mockResolvedValue(
			Response.json({ data: { provider: "GOOGLE" } }),
		);

		expect(await fetchSessionFromBackend()).toEqual({ provider: "GOOGLE" });

		const [url, init] = fetchMock.mock.calls[0];
		expect(url).toBe("http://backend:8080/users/me");
		expect(init.method).toBe("GET");
		expect(new Headers(init.headers).get("cookie")).toBe("SESSION=abc");
	});

	it("401이면 null을 반환함", async () => {
		fetchMock.mockResolvedValue(new Response(null, { status: 401 }));

		expect(await fetchSessionFromBackend()).toBeNull();
	});

	it.each([500, 403])("%i이면 오류가 발생함", async (status) => {
		fetchMock.mockResolvedValue(new Response(null, { status }));

		await expect(fetchSessionFromBackend()).rejects.toThrow();
	});

	it("호출에 실패하면 오류가 발생함", async () => {
		fetchMock.mockRejectedValue(new Error("network"));

		await expect(fetchSessionFromBackend()).rejects.toThrow();
	});
});
