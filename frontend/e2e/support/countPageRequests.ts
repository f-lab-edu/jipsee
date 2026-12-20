import type { Page } from "@playwright/test";

/** 문서 요청과 Next 클라이언트 이동의 RSC 요청 수를 세는 함수 반환 */
export function countPageRequests(page: Page) {
	let count = 0;
	page.on("request", (request) => {
		if (request.isNavigationRequest() || request.url().includes("_rsc=")) {
			count += 1;
		}
	});

	return () => count;
}
