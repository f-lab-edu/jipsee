import { readString } from "@/shared/lib/sentry/readString";

const excludedDigestPrefixes = ["NEXT_REDIRECT;", "NEXT_HTTP_ERROR_FALLBACK;"];
const excludedChatCode = "CHAT_DAILY_LIMIT";

/**
 * Sentry > 전송 제외 오류 판정
 *
 * - notFound(), 401 이동을 포함한 Next.js 이동과 오류 응답 신호는 제외
 * - 챗봇 일일 한도 초과 코드 CHAT_DAILY_LIMIT은 제외
 * - 사용자가 중단한 스트림의 AbortError는 제외
 */
export function isExcludedError(error: unknown): boolean {
	if (typeof error !== "object" || error === null) {
		return false;
	}

	const digest = readString(error, "digest");

	if (
		digest !== undefined &&
		excludedDigestPrefixes.some((prefix) => digest.startsWith(prefix))
	) {
		return true;
	}

	return (
		readString(error, "name") === "AbortError" ||
		readString(error, "code") === excludedChatCode
	);
}
