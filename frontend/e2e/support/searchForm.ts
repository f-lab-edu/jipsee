import type { Page } from "@playwright/test";

/** 화면에 보이는 검색 폼과 그 입력창, 제출 버튼 */
export function searchForm(page: Page) {
	const form = page.getByRole("search").first();
	return {
		form,
		input: form.getByLabel("건물 검색"),
		submitButton: form.getByRole("button", { name: "검색" }).first(),
	};
}
