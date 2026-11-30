import { test as base, expect } from "@playwright/test";
import { makeT, type T } from "./buildingDetail/makeT";
import {
	type AllowedIssue,
	collectConsoleIssues,
} from "./collectConsoleIssues";

/** consoleIssues는 콘솔 오류가 있으면 테스트 끝에서 실패하고, allowedIssues는 일부러 실패를 만드는 테스트가 자기 안에서만 넣는 제외 조건이며, t는 건물 상세 검사 객체임 */
export const test = base.extend<{
	consoleIssues: undefined;
	allowedIssues: AllowedIssue[];
	t: T;
}>({
	// biome-ignore lint/correctness/noEmptyPattern: Playwright가 첫 인자의 구조 분해를 요구함
	allowedIssues: async ({}, use) => {
		await use([]);
	},
	t: async ({ page, colorScheme, allowedIssues }, use) => {
		await use(
			makeT(page, colorScheme === "dark" ? "dark" : "light", allowedIssues),
		);
	},
	consoleIssues: [
		async ({ page, allowedIssues }, use) => {
			const issues = collectConsoleIssues(page, allowedIssues);
			await use(undefined);
			expect(issues).toEqual([]);
		},
		{ auto: true },
	],
});
