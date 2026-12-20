import type { ErrorEvent, EventHint } from "@sentry/nextjs";
import { isExcludedError } from "@/shared/lib/sentry/isExcludedError";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

/**
 * Sentry > 전송 전 처리
 *
 * - 제외 대상 오류이면 이벤트를 보내지 않음
 * - 요청 본문(챗봇 질문 포함)은 이벤트에서 제거
 */
export function beforeSend(
	event: ErrorEvent,
	hint: EventHint,
): Nullable<ErrorEvent> {
	if (isExcludedError(hint.originalException)) {
		return null;
	}

	if (event.request) {
		delete event.request.data;
	}

	return event;
}
