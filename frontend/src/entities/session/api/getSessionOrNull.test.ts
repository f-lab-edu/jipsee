// @vitest-environment node
import { afterEach, describe, expect, it, vi } from "vitest";
import { getSessionOrNull } from "@/entities/session/api/getSessionOrNull";

const getSession = vi.hoisted(() => vi.fn());

vi.mock("@/entities/session/api/getSession", () => ({ getSession }));

describe("getSessionOrNull", () => {
	afterEach(() => {
		getSession.mockReset();
	});

	it("세션 조회에 실패하면 null을 반환함", async () => {
		getSession.mockRejectedValue(new Error("backend"));

		expect(await getSessionOrNull()).toBeNull();
	});
});
