import type { BrowserOptions } from "@sentry/nextjs";
import { beforeSend } from "@/shared/lib/sentry/beforeSend";

type Integrations = Extract<BrowserOptions["integrations"], unknown[]>;

const sessionIntegrationNames = ["BrowserSession", "ProcessSession"];

/**
 * Sentry > 초기화 옵션
 *
 * - 오류 이벤트만 전송: 추적, 세션 리플레이, 프로파일링 옵션을 두지 않음
 * - 사용자 정보 수집 끔(dataCollection.userInfo false), HTTP 본문 수집 끔(httpBodies 빈 배열)
 */
export function createSentryOptions(
	dsn: string,
	overrides: Integrations = [],
): Pick<
	BrowserOptions,
	"dsn" | "dataCollection" | "beforeSend" | "integrations"
> {
	return {
		dsn,
		dataCollection: { userInfo: false, httpBodies: [] },
		beforeSend,
		integrations: (defaults) => [
			...defaults.filter(({ name }) => !sessionIntegrationNames.includes(name)),
			...overrides,
		],
	};
}
