import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import ChatLayout from "./layout";

const notFound = vi.hoisted(() =>
	vi.fn(() => {
		throw new Error("NEXT_NOT_FOUND");
	}),
);

vi.mock("next/navigation", () => ({ notFound }));
vi.mock("@/entities/session/api/getSession", () => ({
	getSession: vi.fn().mockResolvedValue(null),
}));
vi.mock("@/widgets/bottomNav/ui/BottomNav", () => ({ default: () => null }));
vi.mock("@/widgets/footer/ui/Footer", () => ({ default: () => null }));

function renderLayout() {
	return ChatLayout({ children: null } as never);
}

describe("ChatLayout", () => {
	beforeEach(() => {
		vi.stubEnv("NODE_ENV", "development");
		vi.stubEnv("CHAT_ROUTES_FORCE_ENABLED", "true");
	});

	afterEach(() => {
		vi.unstubAllEnvs();
		notFound.mockClear();
	});

	it("덮어쓰기 환경 변수가 없으면 404로 처리함", async () => {
		vi.stubEnv("CHAT_ROUTES_FORCE_ENABLED", "");

		await expect(renderLayout()).rejects.toThrow("NEXT_NOT_FOUND");
		expect(notFound).toHaveBeenCalledOnce();
	});

	it("NODE_ENV가 production이면 덮어쓰기 환경 변수를 무시하고 404로 처리함", async () => {
		vi.stubEnv("NODE_ENV", "production");

		await expect(renderLayout()).rejects.toThrow("NEXT_NOT_FOUND");
		expect(notFound).toHaveBeenCalledOnce();
	});

	it("NODE_ENV가 development이면 덮어쓰기 환경 변수가 적용돼 404로 처리하지 않음", async () => {
		await renderLayout();

		expect(notFound).not.toHaveBeenCalled();
	});
});
