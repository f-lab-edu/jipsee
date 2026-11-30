import type { Page } from "@playwright/test";

/** 테스트가 일부러 일으킨 실패를 콘솔 오류 검사에서 제외하는 조건. 둘 다 주면 모두 맞아야 제외함 */
export interface AllowedIssue {
	text?: RegExp;
	url?: RegExp;
}

function isAllowed(
	allowed: readonly AllowedIssue[],
	text: string,
	url: string,
) {
	return allowed.some(
		(issue) =>
			(issue.text === undefined || issue.text.test(text)) &&
			(issue.url === undefined || issue.url.test(url)),
	);
}

/** 콘솔 오류, hydration 경고, pageerror를 모아 반환함. allowed 조건에 맞는 콘솔 오류만 제외하고 조건은 일부러 실패를 만든 테스트가 자기 안에서만 넣음 */
export function collectConsoleIssues(
	page: Page,
	allowed: readonly AllowedIssue[] = [],
): string[] {
	const issues: string[] = [];
	page.on("console", (message) => {
		const text = message.text();
		if (isAllowed(allowed, text, message.location().url)) return;
		if (
			message.type() === "error" ||
			(message.type() === "warning" && /hydrat/i.test(text))
		) {
			issues.push(`${message.type()}: ${text.slice(0, 200)}`);
		}
	});
	page.on("pageerror", (error) => {
		issues.push(`pageerror: ${String(error.message).slice(0, 200)}`);
	});
	return issues;
}
