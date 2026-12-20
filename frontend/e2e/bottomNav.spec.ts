// 모바일과 태블릿 하단 내비게이션, 흰 세로 열, 하단 푸터 UI TC
// 기대값: 설계 문서(2026-11-12-mobile-nav-card-design.md) 3, 6, 9, 10절과 캔버스 Col*Mobile, Col*Tablet 보드
// 안전 영역 높이는 브라우저에서 값이 0이라 확인하지 않음
// /me는 로그인 상태에서만 열려 TC_SESSION=in일 때만 돌림. 로그인 상태는 쿠키로 정함(e2e/support/mockStorageState.ts). 로그아웃 전제 TC는 TC_SESSION=in이면 건너뜀

import { expect } from "@playwright/test";
import { readColumn } from "./support/bottomNav/readColumn";
import { scrollToEnd } from "./support/bottomNav/scrollToEnd";
import { sameColor } from "./support/buildingDetail/sameColor";
import { buildingPath } from "./support/buildingId";
import { caseId } from "./support/caseId";
import { gotoAndSettle } from "./support/gotoAndSettle";
import {
	CHAT_TAB_OFF,
	isHiddenPolicyPath,
	PHASE1_BOTTOM_NAV_SKIP_REASON,
	PHASE1_POLICY_SKIP_REASON,
	PHASE2_OFF,
	PHASE2_SKIP_REASON,
} from "./support/phase2Routes";
import { readBox } from "./support/policy/readBox";
import { readStyle } from "./support/policy/readStyle";
import { readPixel } from "./support/readPixel";
import { SEARCH_PATH } from "./support/searchFixtures";
import { test } from "./support/test";
import { DESKTOP, MOBILE } from "./support/viewports";
import { waitForFrames } from "./support/waitForFrames";

const TABLET = { width: 768, height: 1024 };
const WIDE = { width: 1280, height: 800 };
const LOGGED_IN = process.env.TC_SESSION === "in";
// 로그인하지 않으면 셋째 탭 이름이 로그인임(2026-11-13 요청). 아이콘은 그대로임
const THIRD_TAB = LOGGED_IN ? "내 정보" : "로그인";
const NAV = '[data-area="bottom-nav"]';
const TAB_HEIGHT = 56;
const FOOTER_HEIGHT = 44;
const LIGHT_WHITE = "rgb(255, 255, 255)";
const DARK_WHITE = "rgb(22, 23, 27)";

const SMALL_SCREENS = [
	{ label: "모바일", viewport: MOBILE, columnWidth: 390, columnX: 0 },
	{ label: "태블릿", viewport: TABLET, columnWidth: 720, columnX: 24 },
] as const;

const NAV_AREAS = ["bottom-nav-home", "bottom-nav-chat", "bottom-nav-me"];

function visibleNavAreas() {
	return NAV_AREAS.filter(
		(area) => !CHAT_TAB_OFF || area !== "bottom-nav-chat",
	);
}

const TABS = [
	{ area: "bottom-nav-home", name: "홈", href: "/" },
	{ area: "bottom-nav-chat", name: "집사", href: "/chat" },
] as const;

// 활성 판정은 설계 문서 3.2절. null이면 aria-current가 없음
const CURRENT_CASES = [
	{ path: "/", tab: "bottom-nav-home", value: "page" },
	{ path: SEARCH_PATH, tab: "bottom-nav-home", value: "true" },
	{ path: buildingPath(1), tab: "bottom-nav-home", value: "true" },
	{ path: "/login", tab: null, value: null },
	{ path: "/policies/terms", tab: null, value: null },
] as const;

const COLUMN_PATHS = [
	{ name: "홈", path: "/" },
	{ name: "검색 결과", path: SEARCH_PATH },
	{ name: "건물 상세", path: buildingPath(1) },
	{ name: "로그인", path: "/login" },
	{ name: "이용약관", path: "/policies/terms" },
	{ name: "개인정보처리방침", path: "/policies/privacy" },
	{ name: "데이터 출처", path: "/policies/data-sources" },
];

// 모든 화면에 하단 바가 없음(설계 문서 10.3절)
const STACK_PATHS = COLUMN_PATHS;

for (const { label, viewport, columnWidth, columnX } of SMALL_SCREENS) {
	for (const colorScheme of ["light", "dark"] as const) {
		test.describe(`${label} ${viewport.width}x${viewport.height} ${colorScheme}`, () => {
			test.use({ viewport, colorScheme });

			if (colorScheme === "light" && label === "모바일") {
				test(`${caseId("NAV", 1)} ${label} 하단 내비게이션이 보이고 탭이 홈, 집사, ${THIRD_TAB} 순서임`, async ({
					page,
				}) => {
					test.skip(PHASE2_OFF, PHASE1_BOTTOM_NAV_SKIP_REASON);
					test.skip(
						CHAT_TAB_OFF,
						"chatRoutesEnabled가 false인 동안 하단 내비게이션에 집사 탭이 없음",
					);
					await gotoAndSettle(page, "/");
					const nav = page.locator(NAV);
					await expect.soft(nav).toBeVisible();
					await expect
						.soft(nav)
						.toHaveAttribute("aria-label", "하단 내비게이션");
					await expect
						.soft(nav.locator("a"))
						.toHaveText(["홈", "집사", THIRD_TAB]);
				});
			}

			if (colorScheme === "light") {
				test(`${caseId("NAV", 2)} ${label} 탭 높이가 56이고 열 폭을 탭 수로 균등하게 나눔`, async ({
					page,
				}) => {
					test.skip(PHASE2_OFF, PHASE1_BOTTOM_NAV_SKIP_REASON);
					const areas = visibleNavAreas();
					await gotoAndSettle(page, "/");
					const boxes = await Promise.all(
						areas.map((area) => readBox(page.locator(`[data-area="${area}"]`))),
					);
					for (const box of boxes) {
						expect
							.soft(box.height, "탭 높이")
							.toBeGreaterThanOrEqual(TAB_HEIGHT);
						expect.soft(box.height, "탭 높이").toBeLessThanOrEqual(TAB_HEIGHT);
						expect
							.soft(box.width, "탭 폭")
							.toBeCloseTo(columnWidth / areas.length, 0);
					}
				});
			}

			if (colorScheme === "light" && label === "모바일") {
				for (const { path, tab, value } of CURRENT_CASES) {
					test(`${caseId("NAV", 3)} ${label} ${path}에서 ${tab ?? "활성 탭 없음"}의 aria-current가 ${value ?? "없음"}임`, async ({
						page,
					}) => {
						test.skip(PHASE2_OFF, PHASE1_BOTTOM_NAV_SKIP_REASON);
						test.skip(
							LOGGED_IN && path === "/login",
							"로그인한 상태에서는 /login이 홈으로 이동함",
						);
						await gotoAndSettle(page, path);
						for (const area of visibleNavAreas()) {
							const link = page.locator(`[data-area="${area}"]`);
							if (area === tab && value !== null) {
								await expect.soft(link).toHaveAttribute("aria-current", value);
							} else {
								await expect.soft(link).not.toHaveAttribute("aria-current");
							}
						}
					});
				}
			}

			if (colorScheme === "light" && label === "모바일") {
				test(`${caseId("NAV", 4)} ${label} 건물 상세를 스크롤해도 내비게이션 아래 끝이 화면 아래와 같음`, async ({
					page,
				}) => {
					test.skip(PHASE2_OFF, PHASE1_BOTTOM_NAV_SKIP_REASON);
					await gotoAndSettle(page, buildingPath(1));
					for (const ratio of [0, 0.5, 1]) {
						await page.evaluate(
							(r) =>
								window.scrollTo(0, document.documentElement.scrollHeight * r),
							ratio,
						);
						await waitForFrames(page);
						const box = await readBox(page.locator(NAV));
						expect
							.soft(
								box.y + box.height,
								`스크롤 ${ratio}에서 내비게이션 아래 끝`,
							)
							.toBeCloseTo(viewport.height, 0);
					}
				});
			}

			for (const { name, path } of STACK_PATHS) {
				if (colorScheme === "light" && label === "모바일") {
					test(`${caseId("NAV", 5)} ${label} ${name}에서 푸터가 내비게이션 바로 위에 붙고 푸터 높이가 44임`, async ({
						page,
					}) => {
						test.skip(PHASE2_OFF && path === "/login", PHASE2_SKIP_REASON);
						test.skip(isHiddenPolicyPath(path), PHASE1_POLICY_SKIP_REASON);
						test.skip(
							LOGGED_IN && path === "/login",
							"로그인한 상태에서는 /login이 홈으로 이동함",
						);
						await gotoAndSettle(page, path);
						const footer = await readBox(page.getByTestId("footer-mobile"));
						// 1단계에서는 내비게이션이 없어 푸터 아래 끝이 화면 아래임(안전 영역은 브라우저에서 0)
						let lowerEdge = viewport.height;
						if (!PHASE2_OFF) {
							const nav = await readBox(page.locator(NAV));
							expect
								.soft(nav.y + nav.height, "내비게이션 아래 끝이 화면 아래")
								.toBeCloseTo(viewport.height, 0);
							lowerEdge = nav.y;
						}
						expect
							.soft(footer.y + footer.height, "푸터 아래 끝이 내비게이션 위 끝")
							.toBeCloseTo(lowerEdge, 0);
						expect
							.soft(footer.height, "푸터 높이")
							.toBeCloseTo(FOOTER_HEIGHT, 0);
					});
				}

				if (colorScheme === "light" && label === "모바일") {
					test(`${caseId("NAV", 6)} ${label} ${name}에서 끝까지 스크롤하면 본문이 푸터 위에서 끝나고 푸터가 내비게이션 바로 위에 있음`, async ({
						page,
					}) => {
						test.skip(PHASE2_OFF && path === "/login", PHASE2_SKIP_REASON);
						test.skip(isHiddenPolicyPath(path), PHASE1_POLICY_SKIP_REASON);
						test.skip(
							LOGGED_IN && path === "/login",
							"로그인한 상태에서는 /login이 홈으로 이동함",
						);
						await gotoAndSettle(page, path);
						await scrollToEnd(page);
						const main = await readBox(page.getByRole("main"));
						const footer = await readBox(page.getByTestId("footer-mobile"));
						const lowerEdge = PHASE2_OFF
							? viewport.height
							: (await readBox(page.locator(NAV))).y;
						expect
							.soft(main.y + main.height, "본문 아래 끝이 푸터 위 끝 이하")
							.toBeLessThanOrEqual(footer.y + 1);
						expect
							.soft(footer.y + footer.height, "푸터 아래 끝이 내비게이션 위 끝")
							.toBeCloseTo(lowerEdge, 0);
					});
				}

				test(`${caseId("NAV", 7)} ${label} ${name}에서 열이 폭 ${columnWidth}의 흰색이고 main에 카드 모양이 없음`, async ({
					page,
				}) => {
					test.skip(PHASE2_OFF && path === "/login", PHASE2_SKIP_REASON);
					test.skip(isHiddenPolicyPath(path), PHASE1_POLICY_SKIP_REASON);
					test.skip(
						LOGGED_IN && path === "/login",
						"로그인한 상태에서는 /login이 홈으로 이동함",
					);
					await gotoAndSettle(page, path);
					const column = await readColumn(page);
					const white = colorScheme === "dark" ? DARK_WHITE : LIGHT_WHITE;
					expect.soft(column.columnBackground, "열 배경").toBe(white);
					expect
						.soft(column.columnBackground, "열과 body 배경이 다름")
						.not.toBe(column.bodyBackground);
					expect
						.soft(column.headerBackground, "헤더 배경이 열 배경과 같음")
						.toBe(column.columnBackground);
					expect.soft(column.columnWidth, "열 폭").toBeCloseTo(columnWidth, 0);
					expect.soft(column.columnX, "열 왼쪽 바깥").toBeCloseTo(columnX, 0);
					expect
						.soft(
							column.viewportWidth - column.columnX - column.columnWidth,
							"열 오른쪽 바깥",
						)
						.toBeCloseTo(columnX, 0);
					expect
						.soft(column.mainWidth, "main 폭이 열 폭과 같음")
						.toBeCloseTo(column.columnWidth, 0);
					expect.soft(column.mainBorderTopWidth, "main 테두리").toBe("0px");
					expect.soft(column.mainBorderRadius, "main 모서리").toBe("0px");
					expect.soft(column.mainMarginLeft, "main 왼쪽 여백").toBe("0px");
					expect.soft(column.mainMarginRight, "main 오른쪽 여백").toBe("0px");
				});
			}

			if (colorScheme === "light" && label === "모바일") {
				test(`${caseId("NAV", 9)} ${label} 건물 상세를 스크롤하기 전과 뒤에 푸터와 내비게이션 위치가 같고 푸터 링크 세 개가 보임`, async ({
					page,
				}) => {
					test.skip(PHASE2_OFF, PHASE1_POLICY_SKIP_REASON);
					await gotoAndSettle(page, buildingPath(1));
					const footerLinks = page.locator('[data-area="footer-mobile"] a');
					await expect
						.soft(footerLinks)
						.toHaveText(["데이터 출처", "이용약관", "개인정보처리방침"]);
					for (let index = 0; index < 3; index++) {
						await expect.soft(footerLinks.nth(index)).toBeInViewport();
					}
					const before = await readBox(
						page.locator('[data-area="footer-mobile"]'),
					);
					await scrollToEnd(page);
					const after = await readBox(
						page.locator('[data-area="footer-mobile"]'),
					);
					expect.soft(after.y, "푸터 y").toBeCloseTo(before.y, 0);
					expect.soft(after.height, "푸터 높이").toBeCloseTo(before.height, 0);
				});
			}

			test(`${caseId("NAV", 10)} ${label} /me에서 열이 폭 ${columnWidth}의 흰색이고 푸터가 내비게이션 바로 위에 있음`, async ({
				page,
			}) => {
				test.skip(PHASE2_OFF, PHASE2_SKIP_REASON);
				test.skip(!LOGGED_IN, "로그인 상태 TC는 TC_SESSION=in일 때만 돌림");
				await gotoAndSettle(page, "/me");
				const column = await readColumn(page);
				const white = colorScheme === "dark" ? DARK_WHITE : LIGHT_WHITE;
				expect.soft(column.columnBackground, "열 배경").toBe(white);
				expect.soft(column.columnWidth, "열 폭").toBeCloseTo(columnWidth, 0);
				expect.soft(column.mainBorderTopWidth, "main 테두리").toBe("0px");
				const footer = await readBox(
					page.locator('[data-area="footer-mobile"]'),
				);
				const nav = await readBox(page.locator(NAV));
				expect
					.soft(footer.y + footer.height, "푸터 아래 끝이 내비게이션 위 끝")
					.toBeCloseTo(nav.y, 0);
				expect
					.soft(nav.y + nav.height, "내비게이션 아래 끝이 화면 아래")
					.toBeCloseTo(viewport.height, 0);
			});

			if (colorScheme === "light" && label === "모바일") {
				test(`${caseId("NAV", 11)} ${label} /me에서 내 정보 탭의 aria-current가 page이고 href가 /me임`, async ({
					page,
				}) => {
					test.skip(PHASE2_OFF, PHASE2_SKIP_REASON);
					test.skip(!LOGGED_IN, "로그인 상태 TC는 TC_SESSION=in일 때만 돌림");
					await gotoAndSettle(page, "/me");
					const link = page.locator('[data-area="bottom-nav-me"]');
					await expect.soft(link).toHaveAttribute("aria-current", "page");
					await expect.soft(link).toHaveAttribute("href", "/me");
				});
			}
		});
	}

	// 링크, 메타, 포커스는 모바일과 태블릿이 같으므로 모바일에서만 돌림
	if (label === "모바일") {
		test.describe(`${label} ${viewport.width}x${viewport.height} 링크`, () => {
			test.use({ viewport, colorScheme: "light" });

			for (const { area, name, href } of TABS) {
				test(`${caseId("NAV", 12)} ${label} ${name} 탭의 href가 ${href}임`, async ({
					page,
				}) => {
					test.skip(PHASE2_OFF, PHASE1_BOTTOM_NAV_SKIP_REASON);
					test.skip(
						CHAT_TAB_OFF && area === "bottom-nav-chat",
						"chatRoutesEnabled가 false인 동안 집사 탭이 없어 href를 확인할 수 없음",
					);
					await gotoAndSettle(page, "/");
					await expect
						.soft(page.locator(`[data-area="${area}"]`))
						.toHaveAttribute("href", href);
				});
			}

			test(`${caseId("NAV", 13)} ${label} 로그인하지 않으면 내 정보 탭의 href가 /login?next=%2Fme임`, async ({
				page,
			}) => {
				test.skip(PHASE2_OFF, PHASE2_SKIP_REASON);
				test.skip(LOGGED_IN, "로그아웃 TC는 TC_SESSION이 없을 때만 돌림");
				await gotoAndSettle(page, "/");
				await expect
					.soft(page.locator('[data-area="bottom-nav-me"]'))
					.toHaveAttribute("href", "/login?next=%2Fme");
			});

			test(`${caseId("NAV", 14)} ${label} viewport 메타에 viewport-fit=cover가 있음`, async ({
				page,
			}) => {
				await gotoAndSettle(page, "/");
				const content = await page
					.locator('meta[name="viewport"]')
					.getAttribute("content");
				expect
					.soft(content, "viewport content")
					.toContain("viewport-fit=cover");
			});
		});
	}
}

for (const { label, viewport } of [
	{ label: "1280", viewport: WIDE },
	{ label: "1440", viewport: DESKTOP },
]) {
	test.describe(`데스크톱 ${label} light`, () => {
		test.use({ viewport, colorScheme: "light" });

		test(`${caseId("NAV", 16)} ${label}에서는 하단 내비게이션이 숨겨짐`, async ({
			page,
		}) => {
			await gotoAndSettle(page, "/");
			await expect.soft(page.locator(NAV)).toBeHidden();
		});

		for (const { name, path } of COLUMN_PATHS) {
			test(`${caseId("NAV", 17)} ${label}에서 ${name}의 열 배경이 투명이고 main에 카드 모양이 없고 푸터가 본문 아래에서 스크롤과 함께 움직임`, async ({
				page,
			}) => {
				test.skip(PHASE2_OFF && path === "/login", PHASE2_SKIP_REASON);
				test.skip(isHiddenPolicyPath(path), PHASE1_POLICY_SKIP_REASON);
				test.skip(
					LOGGED_IN && path === "/login",
					"로그인한 상태에서는 /login이 홈으로 이동함",
				);
				await gotoAndSettle(page, path);
				// 열 배경이 투명이면 본문 왼쪽 바깥에 하늘빛 페이지 배경이 그대로 보임
				const mainTop = await readBox(page.getByRole("main"));
				const body = await readStyle(page.locator("body"), [
					"background-color",
				]);
				expect
					.soft(
						sameColor(
							await readPixel(page, 5, mainTop.y + 60),
							body["background-color"],
						),
						"열 배경이 투명",
					)
					.toBe(true);
				const main = await readStyle(page.getByRole("main"), [
					"border-top-width",
					"border-top-left-radius",
				]);
				expect.soft(main["border-top-width"], "테두리").toBe("0px");
				expect.soft(main["border-top-left-radius"], "모서리").toBe("0px");
				const footer = page.getByTestId("footer-desktop");
				const mainBox = await readBox(page.getByRole("main"));
				const before = await readBox(footer);
				expect
					.soft(before.y, "푸터가 본문 아래에 놓임")
					.toBeGreaterThanOrEqual(mainBox.y + mainBox.height - 1);
				const scrollable = await page.evaluate(
					(height) => document.documentElement.scrollHeight - height,
					viewport.height,
				);
				if (scrollable >= 100) {
					await page.evaluate(() => window.scrollTo(0, 100));
					await waitForFrames(page);
					const after = await readBox(footer);
					expect
						.soft(before.y - after.y, "스크롤한 만큼 푸터가 올라감")
						.toBeCloseTo(100, 0);
				}
			});
		}

		test(`${caseId("NAV", 18)} ${label}에서 데스크톱 헤더에 그림자가 없음`, async ({
			page,
		}) => {
			await gotoAndSettle(page, "/");
			// 그림자가 있으면 헤더 바로 아래 점의 색이 하늘빛 페이지 배경과 달라짐
			const header = await readBox(page.getByRole("banner"));
			const body = await readStyle(page.locator("body"), ["background-color"]);
			expect
				.soft(
					sameColor(
						await readPixel(
							page,
							header.x + header.width / 2,
							header.y + header.height + 3,
						),
						body["background-color"],
					),
					"그림자 없음",
				)
				.toBe(true);
		});
	});
}
