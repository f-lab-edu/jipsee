import type { Page } from "@playwright/test";

/** testId 요소가 한 번이라도 나타나면 body에 data-skeleton-seen을 남김 */
export async function watchRouteSkeleton(
	page: Page,
	testId = "result-skeleton",
) {
	await page.evaluate((id) => {
		new MutationObserver(() => {
			if (document.querySelector(`[data-testid="${id}"]`)) {
				document.body.dataset.skeletonSeen = "true";
			}
		}).observe(document.body, { childList: true, subtree: true });
	}, testId);
}
