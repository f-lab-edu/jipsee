import { render, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { loginCopy } from "@/pages/login/config/loginCopy";
import LoginIntro from "@/pages/login/ui/LoginIntro";

describe("LoginIntro", () => {
	afterEach(() => {
		vi.unstubAllEnvs();
	});

	it("챗봇 공개 전에는 챗봇 안내 문구를 숨김", () => {
		vi.stubEnv("CHAT_ROUTES_FORCE_ENABLED", "");

		render(<LoginIntro titleId="login-title" />);

		expect(screen.getByRole("heading", { level: 1 })).toBeDefined();
		expect(screen.queryByText(loginCopy.description)).toBeNull();
	});

	it("챗봇 경로가 켜지면 챗봇 안내 문구를 보임", () => {
		vi.stubEnv("CHAT_ROUTES_FORCE_ENABLED", "true");

		render(<LoginIntro titleId="login-title" />);

		expect(screen.getByText(loginCopy.description)).toBeDefined();
	});
});
