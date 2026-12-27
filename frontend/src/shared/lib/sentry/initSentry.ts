import * as Sentry from "@sentry/nextjs";
import { createSentryOptions } from "@/shared/lib/sentry/createSentryOptions";

/**
 * Sentry > 초기화
 *
 * - dsn이 없거나 빈 값이면 Sentry.init을 호출하지 않음
 */
export function initSentry(
	dsn: string | undefined,
	overrides?: Parameters<typeof createSentryOptions>[1],
) {
	if (!dsn) {
		return;
	}

	Sentry.init(createSentryOptions(dsn, overrides));
}
