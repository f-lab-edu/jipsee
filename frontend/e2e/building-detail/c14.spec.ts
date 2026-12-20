// S2 건물 상세 C14: 주변 전월세 거래 더 보기
// 기대값 출처: 화면 명세 3절 S2 4번 행("거래는 20건씩 표시하고 다음 거래가 있으면 '더 보기' 버튼을 표시함", 건수는 조건에 맞는 거래 N건, 두 조건을 고르면 새 조건으로 다시 조회함)
//   더 보기 문구는 검색 결과 더 보기(S1P)와 같음
// 목업 건물 번호 6(11440-망원동-30-1)의 전세 45건(20, 20, 5)과 월세 21건(20, 1). 번호 1은 전세 14건

import { expect } from "@playwright/test";
import { c14Nearby } from "../support/buildingDetail/c14Nearby";
import { buildingPath } from "../support/buildingId";
import { caseId } from "../support/caseId";
import { countPageRequests } from "../support/countPageRequests";
import { NEARBY_DEALS_FAILURE } from "../support/expectedIssues";
import { gotoAndSettle } from "../support/gotoAndSettle";
import { test } from "../support/test";
import { DESKTOP, MOBILE } from "../support/viewports";
import { waitForQuiet } from "../support/waitForQuiet";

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

const NEARBY_API = "**/nearby-deals*";
const TOO_MANY_REQUESTS = "요청이 많아요. 잠시 후 다시 시도해 주세요";
const TEMPORARY_ERROR = "일시적인 오류가 발생했어요";

for (const [index, { label, viewport, layout }] of LAYOUTS.entries()) {
	test.describe(`${label} ${viewport.width}x${viewport.height} light 주변 거래 제자리 조회`, () => {
		test.use({ viewport, colorScheme: "light" });

		async function chooseWolse(page: import("@playwright/test").Page) {
			await page.getByRole("combobox", { name: "유형" }).click();
			await page.getByRole("option", { name: "월세", exact: true }).click();
		}

		test(`${caseId("C37", 1 + index * 10)} ${label} 필터를 바꾸면 페이지 요청 없이 목록과 건수, 주소가 바뀌고 스크롤 위치가 유지됨`, async ({
			page,
		}) => {
			await gotoAndSettle(page, buildingPath(PAGING_ID));
			const { items, summary } = c14Nearby(page, layout);
			await page
				.getByRole("combobox", { name: "유형" })
				.scrollIntoViewIfNeeded();
			const pageRequests = countPageRequests(page);
			const nearbyRequests: string[] = [];
			page.on("request", (request) => {
				if (request.url().includes("/nearby-deals")) {
					nearbyRequests.push(request.url());
				}
			});

			await chooseWolse(page);

			await expect(page).toHaveURL(/type=wolse/);
			const scrollBefore = await page.evaluate(() => window.scrollY);
			await expect(summary).toHaveText("21건");
			await expect(items).toHaveCount(PAGE_SIZE);
			expect(pageRequests()).toBe(0);
			expect(nearbyRequests).toHaveLength(1);
			expect(nearbyRequests[0]).toContain("page=0");
			expect(await page.evaluate(() => window.scrollY)).toBe(scrollBefore);
		});

		test(`${caseId("C37", 2 + index * 10)} ${label} 요청이 429이면 주변 거래 영역이 요청 제한 상태가 되고 다시 시도는 페이지 요청 없이 같은 조건의 요청을 보냄`, async ({
			page,
			allowedIssues,
		}) => {
			allowedIssues.push(...NEARBY_DEALS_FAILURE);
			await gotoAndSettle(page, buildingPath(PAGING_ID));
			const { items, summary, section, errorBand } = c14Nearby(page, layout);
			let limited = true;
			const types: string[] = [];
			await page.route(NEARBY_API, async (route) => {
				types.push(
					new URL(route.request().url()).searchParams.get("type") ?? "",
				);
				if (limited) {
					await route.fulfill({ status: 429, body: "x" });
					return;
				}
				await route.continue();
			});
			const pageRequests = countPageRequests(page);

			await chooseWolse(page);

			await expect(errorBand).toContainText(TOO_MANY_REQUESTS);
			await expect(
				section.getByRole("button", { name: "다시 시도" }),
			).toBeVisible();
			await expect(
				section.getByRole("link", { name: "홈으로 가기" }),
			).toHaveCount(0);
			await expect(items).toHaveCount(0);
			await expect(page).toHaveURL(/type=wolse/);

			limited = false;
			await section.getByRole("button", { name: "다시 시도" }).click();

			await expect(summary).toHaveText("21건");
			await expect(errorBand).toHaveCount(0);
			expect(types).toEqual(["wolse", "wolse"]);
			expect(pageRequests()).toBe(0);
		});

		test(`${caseId("C37", 3 + index * 10)} ${label} 요청이 502이면 영역 오류 상태가 되고 다시 시도는 페이지 요청 없이 같은 요청을 보냄`, async ({
			page,
			allowedIssues,
		}) => {
			allowedIssues.push(...NEARBY_DEALS_FAILURE);
			await gotoAndSettle(page, buildingPath(PAGING_ID));
			const { section, errorBand } = c14Nearby(page, layout);
			await page.route(NEARBY_API, async (route) => {
				await route.fulfill({
					status: 502,
					json: { code: "NEARBY_DEALS_FAILED" },
				});
			});
			const pageRequests = countPageRequests(page);

			await chooseWolse(page);
			await expect(errorBand).toContainText(TEMPORARY_ERROR);

			const retried = page.waitForRequest(NEARBY_API);
			await section.getByRole("button", { name: "다시 시도" }).click();
			await retried;

			await expect(errorBand).toContainText(TEMPORARY_ERROR);
			expect(pageRequests()).toBe(0);
		});

		test(`${caseId("C37", 4 + index * 10)} ${label} 뒤로 가기와 앞으로 가기는 페이지 요청 없이 그 주소의 조건으로 목록을 바꿈`, async ({
			page,
		}) => {
			await gotoAndSettle(page, buildingPath(PAGING_ID));
			const { summary } = c14Nearby(page, layout);
			await expect(summary).toHaveText("45건");
			await chooseWolse(page);
			await expect(summary).toHaveText("21건");
			const pageRequests = countPageRequests(page);

			await page.goBack();
			await expect(summary).toHaveText("45건");

			await page.goForward();
			await expect(page).toHaveURL(/type=wolse/);
			await expect(summary).toHaveText("21건");
			expect(pageRequests()).toBe(0);
		});

		test(`${caseId("C37", 5 + index * 10)} ${label} 뒤로 가기 때 요청이 429이면 영역이 요청 제한 상태가 되고 다시 시도하면 그 주소의 조건으로 바뀜`, async ({
			page,
			allowedIssues,
		}) => {
			allowedIssues.push(...NEARBY_DEALS_FAILURE);
			await gotoAndSettle(page, buildingPath(PAGING_ID));
			const { summary, section, errorBand } = c14Nearby(page, layout);
			await expect(summary).toHaveText("45건");
			await chooseWolse(page);
			await expect(summary).toHaveText("21건");
			let limited = true;
			await page.route(NEARBY_API, async (route) => {
				if (limited) {
					await route.fulfill({ status: 429, body: "x" });
					return;
				}
				await route.continue();
			});
			const pageRequests = countPageRequests(page);

			await page.goBack();
			await expect(errorBand).toContainText(TOO_MANY_REQUESTS);

			limited = false;
			await section.getByRole("button", { name: "다시 시도" }).click();
			await expect(summary).toHaveText("45건");
			expect(pageRequests()).toBe(0);
		});

		test(`${caseId("C37", 6 + index * 10)} ${label} 필터를 연달아 바꾸고 첫 응답이 늦게 도착해도 마지막 요청의 결과와 주소를 유지함`, async ({
			page,
		}) => {
			await gotoAndSettle(page, buildingPath(PAGING_ID));
			const { summary } = c14Nearby(page, layout);
			let release: () => void = () => undefined;
			const gate = new Promise<void>((resolve) => {
				release = resolve;
			});
			let calls = 0;
			await page.route(NEARBY_API, async (route) => {
				calls += 1;
				if (calls === 1) {
					await gate;
					await route.continue().catch(() => undefined);
					return;
				}
				await route.continue();
			});

			await chooseWolse(page);
			await page.getByRole("combobox", { name: "기간" }).click();
			await page.getByRole("option", { name: "6개월", exact: true }).click();
			await expect(page).toHaveURL(/period=6/);
			await expect(page).toHaveURL(/type=wolse/);
			const settled = await summary.textContent();

			release();
			await waitForQuiet(page);

			await expect(summary).toHaveText(settled ?? "");
			await expect(page).toHaveURL(/period=6/);
			await expect(page).toHaveURL(/type=wolse/);
		});

		test(`${caseId("C37", 7 + index * 10)} ${label} 필터를 제자리로 바꾼 뒤 다른 화면으로 이동했다가 뒤로 가면 그 주소의 조건과 목록이 복원됨`, async ({
			page,
		}) => {
			await gotoAndSettle(page, buildingPath(PAGING_ID));
			const { summary } = c14Nearby(page, layout);
			await chooseWolse(page);
			await expect(page).toHaveURL(/type=wolse/);
			await expect(summary).toHaveText("21건");

			await page.getByRole("banner").getByRole("link").first().click();
			await expect(page).not.toHaveURL(/\/buildings\//);

			await page.goBack();
			await expect(page).toHaveURL(/type=wolse/);
			await expect(summary).toHaveText("21건");
			await expect(page.getByRole("combobox", { name: "유형" })).toContainText(
				"월세",
			);
		});

		test(`${caseId("C37", 8 + index * 10)} ${label} 필터를 제자리로 바꾼 뒤 다른 화면에서 뒤로 가 주소의 조건으로 다시 조회하는 동안 이전 목록 대신 스켈레톤을 보여 주고 응답이 오면 목록으로 바뀜`, async ({
			page,
		}) => {
			await gotoAndSettle(page, buildingPath(PAGING_ID));
			const { summary, section } = c14Nearby(page, layout);
			await chooseWolse(page);
			await expect(page).toHaveURL(/type=wolse/);
			await expect(summary).toHaveText("21건");
			await page.getByRole("banner").getByRole("link").first().click();
			await expect(page).not.toHaveURL(/\/buildings\//);
			let release: () => void = () => undefined;
			const gate = new Promise<void>((resolve) => {
				release = resolve;
			});
			await page.route(NEARBY_API, async (route) => {
				await gate;
				await route.continue().catch(() => undefined);
			});

			await page.goBack();
			await expect(page).toHaveURL(/type=wolse/);
			await expect(section.getByTestId("result-skeleton")).toBeVisible();
			await expect(summary).toHaveCount(0);

			release();
			await waitForQuiet(page);

			await expect(section.getByTestId("result-skeleton")).toHaveCount(0);
			await expect(summary).toHaveText("21건");
		});
	});
}
