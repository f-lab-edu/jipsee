/**
 * Sentry > 객체 문자열 속성 조회
 *
 * - 속성 값이 문자열이면 그 값을, 아니면 undefined 반환
 */
export function readString(subject: object, key: string): string | undefined {
	const value = (subject as Record<string, unknown>)[key];

	if (typeof value === "string") {
		return value;
	}

	return undefined;
}
