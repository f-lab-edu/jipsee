import type { Page } from "@playwright/test";

type NearbyLayout = "mobile" | "desktop";

/** 화면 폭에 맞는 주변 거래 영역과 그 안의 요소. 데스크톱 표의 머리 행은 거래 행에서 뺌 */
export function c14Nearby(page: Page, layout: NearbyLayout) {
	const section = page.getByRole("region", { name: "주변 전월세 거래" });
	const items =
		layout === "mobile"
			? section.getByRole("listitem")
			: section.getByRole("row").filter({ has: page.getByRole("cell") });

	return {
		section,
		items,
		moreButton: section.getByRole("button", { name: "더 보기" }),
		errorBand: section.getByRole("alert"),
		retryButton: section.getByRole("button", { name: "다시 시도" }),
		summary: section.getByText(/^\d+건$/),
	};
}
