import type { BrowserOptions } from "@sentry/nextjs";
import { beforeSend } from "@/shared/lib/sentry/beforeSend";

/**
 * Sentry > 초기화 옵션
 *
 * - dsn이 없거나 빈 값이면 초기화하지 않음(enabled false)
 * - 오류 이벤트만 전송: 추적, 세션 리플레이, 프로파일링 옵션을 두지 않음
 * - 사용자 정보 수집 끔(dataCollection.userInfo false), HTTP 본문 수집 끔(httpBodies 빈 배열)
 */
export function createSentryOptions(
	dsn: string | undefined,
): Pick<BrowserOptions, "dsn" | "enabled" | "dataCollection" | "beforeSend"> {
	return {
		dsn: dsn || undefined,
		enabled: Boolean(dsn),
		dataCollection: { userInfo: false, httpBodies: [] },
		beforeSend,
	};
}
