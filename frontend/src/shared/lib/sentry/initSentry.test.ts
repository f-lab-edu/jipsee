import * as Sentry from "@sentry/nextjs";
import { afterEach, describe, expect, it } from "vitest";
import { initSentry } from "@/shared/lib/sentry/initSentry";

describe("initSentry", () => {
	afterEach(async () => {
		await Sentry.close();
		Sentry.getCurrentScope().setClient(undefined);
	});

	it.each([undefined, ""])("DSN이 %j이면 Sentry를 초기화하지 않음", (value) => {
		initSentry(value);

		expect(Sentry.getClient()).toBeUndefined();
	});
});
