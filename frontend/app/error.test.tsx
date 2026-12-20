import * as Sentry from "@sentry/nextjs";
import { render } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import RootError from "./error";

vi.mock("@sentry/nextjs", () => ({ captureException: vi.fn() }));
vi.mock("@/entities/session/model/useSession", () => ({
	useSession: () => null,
}));
vi.mock("@/pages/status/ui/StatusScreen", () => ({ default: () => null }));

describe("RootError", () => {
	afterEach(() => {
		vi.mocked(Sentry.captureException).mockClear();
	});

	it("digest가 없는 클라이언트 오류는 Sentry로 전송함", () => {
		const error = new Error("클라이언트 오류");

		render(<RootError error={error} reset={() => {}} />);

		expect(Sentry.captureException).toHaveBeenCalledExactlyOnceWith(error);
	});

	it("digest가 있는 서버 오류는 서버에서 이미 전송했으므로 Sentry로 전송하지 않음", () => {
		const error = Object.assign(new Error("서버 오류"), { digest: "123" });

		render(<RootError error={error} reset={() => {}} />);

		expect(Sentry.captureException).not.toHaveBeenCalled();
	});
});
