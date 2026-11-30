import type { Page } from "@playwright/test";
import { waitForFrames } from "./waitForFrames";

/** 문서 로드, 네트워크 유휴, 글꼴 로딩, 두 프레임 순서로 기다림. 시간을 정해 두고 기다리지 않음 */
export async function waitForPageReady(page: Page) {
	await page.waitForLoadState("load");
	await page.waitForLoadState("networkidle");
	await page.evaluate(() => document.fonts.ready.then(() => undefined));
	await waitForFrames(page);
}
