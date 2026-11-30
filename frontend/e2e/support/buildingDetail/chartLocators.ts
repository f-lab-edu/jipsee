import type { Page } from "@playwright/test";

/** 거래 이력 영역의 그래프, 범례, 축 문구를 역할과 글자로 찾음. 범례와 축 문구는 거래 목록보다 앞에 있어 첫 번째 요소가 그래프 쪽임 */
export function chartOf(page: Page) {
	const region = page.getByRole("region", { name: "거래 이력" });
	return {
		region,
		graph: region.getByRole("img", { name: /^거래 금액 점 그래프/ }),
		legendItem: (text: string) =>
			region.getByText(text, { exact: true }).first(),
		axisLabel: (text: string) =>
			region.getByText(text, { exact: true }).first(),
	};
}
