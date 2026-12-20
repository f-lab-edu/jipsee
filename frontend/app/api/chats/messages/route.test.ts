// @vitest-environment node
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { POST } from "./route";

const getSession = vi.hoisted(() => vi.fn());
const postChatMessage = vi.hoisted(() => vi.fn());

vi.mock("@/entities/session/api/getSession", () => ({ getSession }));
vi.mock("@/shared/config/phase2Routes", () => ({ phase2RoutesEnabled: true }));
vi.mock("@/entities/chat/api/postChatMessage", () => ({ postChatMessage }));

const SITE_ORIGIN = "https://jipsee.example";

function createRequest(headers: Record<string, string>): Request {
	return new Request("http://127.0.0.1:3000/api/chats/messages", {
		method: "POST",
		headers,
	});
}

describe("POST /api/chats/messages", () => {
	beforeEach(() => {
		vi.stubEnv("SITE_URL", SITE_ORIGIN);
		vi.stubEnv("NODE_ENV", "development");
		vi.stubEnv("CHAT_ROUTES_FORCE_ENABLED", "true");
		getSession.mockResolvedValue({ provider: "google" });
		postChatMessage.mockResolvedValue(new Response("stream"));
	});

	afterEach(() => {
		vi.unstubAllEnvs();
		getSession.mockReset();
		postChatMessage.mockReset();
	});

	it.each([
		["다른 출처이면", { origin: "https://evil.example" }],
		["요청 주소의 내부 출처이면", { origin: "http://127.0.0.1:3000" }],
		["없으면", {}],
	])(
		"Origin이 %s 질문을 전송하지 않고 403을 반환함",
		async (_label, headers) => {
			const response = await POST(createRequest(headers));

			expect(response.status).toBe(403);
			expect(postChatMessage).not.toHaveBeenCalled();
		},
	);

	it("Origin이 SITE_URL과 같으면 질문을 전송함", async () => {
		const response = await POST(createRequest({ origin: SITE_ORIGIN }));

		expect(response.status).toBe(200);
		expect(postChatMessage).toHaveBeenCalledOnce();
	});

	it("로그인하지 않았으면 401을 반환함", async () => {
		getSession.mockResolvedValue(null);

		const response = await POST(createRequest({ origin: SITE_ORIGIN }));

		expect(response.status).toBe(401);
	});

	it("덮어쓰기 환경 변수가 없으면 질문을 전송하지 않고 404를 반환함", async () => {
		vi.stubEnv("CHAT_ROUTES_FORCE_ENABLED", "");

		const response = await POST(createRequest({ origin: SITE_ORIGIN }));

		expect(response.status).toBe(404);
		expect(postChatMessage).not.toHaveBeenCalled();
	});

	it("NODE_ENV가 production이면 덮어쓰기 환경 변수를 무시하고 404를 반환함", async () => {
		vi.stubEnv("NODE_ENV", "production");

		const response = await POST(createRequest({ origin: SITE_ORIGIN }));

		expect(response.status).toBe(404);
		expect(postChatMessage).not.toHaveBeenCalled();
	});

	it("NODE_ENV가 development이면 덮어쓰기 환경 변수가 적용돼 404를 반환하지 않음", async () => {
		const response = await POST(createRequest({ origin: SITE_ORIGIN }));

		expect(response.status).not.toBe(404);
	});
});
