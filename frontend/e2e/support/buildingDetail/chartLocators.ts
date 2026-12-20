import type { Page } from "@playwright/test";

export function chartOf(page: Page) {
	const region = page.getByRole("region", { name: "거래 이력" });
	return {
		region,
		graph: region.getByRole("img", { name: /^거래 금액 점 그래프/ }),
		legendItem: (text: string) =>
			region
				.locator('[data-area^="deal-chart-legend"]')
				.getByText(text, { exact: true })
				.first(),
	};
}
