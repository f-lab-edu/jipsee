// S2 건물 상세 C14: 주변 전월세 거래 더 보기
// 기대값 출처: 화면 명세 3절 S2 4번 행("거래는 20건씩 표시하고 다음 거래가 있으면 '더 보기' 버튼을 표시함", 건수는 조건에 맞는 거래 N건, 두 조건을 고르면 새 조건으로 다시 조회함)
//   더 보기 문구는 검색 결과 더 보기(S1P)와 같음
// 목업 건물 번호 6(11440-망원동-30-1)의 전세 45건(20, 20, 5)과 월세 21건(20, 1). 번호 1은 전세 14건

import { expect } from "@playwright/test";
import { c14Nearby } from "../support/buildingDetail/c14Nearby";
import { buildingPath } from "../support/buildingId";
import { caseId } from "../support/caseId";
import { NEARBY_DEALS_FAILURE } from "../support/expectedIssues";
import { gotoAndSettle } from "../support/gotoAndSettle";
import { test } from "../support/test";
import { DESKTOP, MOBILE } from "../support/viewports";

const PAGE_SIZE = 20;
const LAYOUTS = [
	{ label: "모바일", viewport: MOBILE, layout: "mobile" },
	{ label: "데스크톱", viewport: DESKTOP, layout: "desktop" },
] as const;
const PAGING_ID = 6;
const FEW_ID = 1;

for (const [index, { label, viewport, layout }] of LAYOUTS.entries()) {
	test.describe(`${label} ${viewport.width}x${viewport.height} light 주변 거래 더 보기`, () => {
		test.use({ viewport, colorScheme: "light" });

		test(`${caseId("C14", 1 + index)} ${label} 거래가 20건을 넘으면 처음에는 20건과 더 보기 버튼이 있고 버튼이 목록 끝 아래에 놓임`, async ({
			page,
		}) => {
			await gotoAndSettle(page, buildingPath(PAGING_ID));
			const { items, moreButton, summary } = c14Nearby(page, layout);

			await expect(items).toHaveCount(PAGE_SIZE);
			await expect(moreButton).toBeVisible();
			await expect(summary).toHaveText("45건");

			const lastBox = await items.last().boundingBox();
			const buttonBox = await moreButton.boundingBox();

			expect
				.soft(buttonBox?.y ?? 0)
				.toBeGreaterThan((lastBox?.y ?? 0) + (lastBox?.height ?? 0));
		});

		test(`${caseId("C14", 3 + index)} ${label} 더 보기를 누르면 20건이 목록 끝에 붙고 마지막 페이지에서 버튼이 사라지며 건수는 그대로임`, async ({
			page,
		}) => {
			await gotoAndSettle(page, buildingPath(PAGING_ID));
			const { items, moreButton, summary } = c14Nearby(page, layout);
			const firstPage = await items.allInnerTexts();

			await moreButton.click();
			await expect(items).toHaveCount(PAGE_SIZE * 2);
			await expect(moreButton).toBeVisible();
			await expect(summary).toHaveText("45건");
			// 첫 페이지 거래는 그대로 위에 있고 새 거래가 뒤에 붙음
			expect((await items.allInnerTexts()).slice(0, PAGE_SIZE)).toEqual(
				firstPage,
			);

			await moreButton.click();
			await expect(items).toHaveCount(45);
			await expect(moreButton).toHaveCount(0);
			await expect(summary).toHaveText("45건");
		});

		test(`${caseId("C14", 5 + index)} ${label} 월세 21건은 20건과 더 보기 버튼으로 시작하고 누르면 1건이 붙고 버튼이 사라짐`, async ({
			page,
		}) => {
			await gotoAndSettle(page, `${buildingPath(PAGING_ID)}?type=wolse`);
			const { items, moreButton } = c14Nearby(page, layout);

			await expect(items).toHaveCount(PAGE_SIZE);
			await moreButton.click();
			await expect(items).toHaveCount(21);
			await expect(moreButton).toHaveCount(0);
		});

		test(`${caseId("C14", 7 + index)} ${label} 거래가 20건 이하이면 더 보기 버튼이 없음`, async ({
			page,
		}) => {
			await gotoAndSettle(page, buildingPath(FEW_ID));
			const { items, moreButton } = c14Nearby(page, layout);

			await expect(items).toHaveCount(14);
			await expect(moreButton).toHaveCount(0);
		});

		test(`${caseId("C14", 9 + index)} ${label} 더 보기로 목록을 늘린 뒤 기간이나 유형을 바꾸면 처음 20건부터 다시 시작함`, async ({
			page,
		}) => {
			await gotoAndSettle(page, buildingPath(PAGING_ID));
			const { items, moreButton } = c14Nearby(page, layout);

			await moreButton.click();
			await expect(items).toHaveCount(PAGE_SIZE * 2);

			await page.getByRole("combobox", { name: "기간" }).click();
			await page.getByRole("option", { name: "24개월", exact: true }).click();
			await expect(page).toHaveURL(/period=24/);
			await expect(items).toHaveCount(PAGE_SIZE);
			await expect(moreButton).toBeVisible();

			await moreButton.click();
			await expect(items).toHaveCount(PAGE_SIZE * 2);

			await page.getByRole("combobox", { name: "유형" }).click();
			await page.getByRole("option", { name: "월세", exact: true }).click();
			await expect(page).toHaveURL(/type=wolse/);
			await expect(items).toHaveCount(PAGE_SIZE);
			await expect(moreButton).toBeVisible();
		});

		test(`${caseId("C14", 11 + index)} ${label} 더 보기 요청이 실패하면 오류 띠와 다시 시도 버튼이 나오고 다시 시도하면 같은 페이지가 붙음`, async ({
			page,
			allowedIssues,
		}) => {
			allowedIssues.push(...NEARBY_DEALS_FAILURE);
			await gotoAndSettle(page, buildingPath(PAGING_ID));
			const { items, moreButton, errorBand, retryButton } = c14Nearby(
				page,
				layout,
			);
			let failed = false;

			await page.route("**/nearby-deals*", async (route) => {
				if (failed) {
					await route.continue();
					return;
				}

				failed = true;
				await route.fulfill({
					status: 502,
					json: { code: "NEARBY_DEALS_FAILED" },
				});
			});

			await moreButton.click();
			await expect(errorBand).toBeVisible();
			await expect(items).toHaveCount(PAGE_SIZE);
			await expect(errorBand).toContainText("일시적인 오류가 발생했어요");

			await retryButton.click();
			await expect(items).toHaveCount(PAGE_SIZE * 2);
			await expect(errorBand).toHaveCount(0);
		});
	});
}
