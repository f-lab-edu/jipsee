import type { Page } from "@playwright/test";

/** 스켈레톤이 한 번이라도 나타나면 body에 data-skeleton-seen을 남김 */
export async function watchRouteSkeleton(page: Page) {
	await page.evaluate(() => {
		new MutationObserver(() => {
			if (document.querySelector('[data-testid="result-skeleton"]')) {
				document.body.dataset.skeletonSeen = "true";
			}
		}).observe(document.body, { childList: true, subtree: true });
	});
}
