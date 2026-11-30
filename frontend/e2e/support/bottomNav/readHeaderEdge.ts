import type { Page } from "@playwright/test";

/** 보이는 헤더 바의 아래, 위 테두리 두께와 색, 그림자를 읽어 반환함 */
export async function readHeaderEdge(page: Page) {
	return page
		.getByTestId("header-bar")
		.filter({ visible: true })
		.evaluate((element) => {
			const style = getComputedStyle(element);
			return {
				borderBottomWidth: style.borderBottomWidth,
				borderBottomColor: style.borderBottomColor,
				borderTopWidth: style.borderTopWidth,
				borderTopColor: style.borderTopColor,
				boxShadow: style.boxShadow,
			};
		});
}
