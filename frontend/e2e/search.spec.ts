// 기대값은 구현이 아니라 설계 문서(2026-11-01-stage1-search-design.md)와 메타데이터 작업 지시 명세에서 가져옴.
// 검색어가 비었거나 공백뿐이면 폼이 제출되지 않음. 제목은 "{화면 제목} | 집씨" 템플릿이고 홈은 "집씨"임.

import { expect } from "@playwright/test";
import { buildingPath } from "./support/buildingId";
import { caseId } from "./support/caseId";
import { countPageRequests } from "./support/countPageRequests";
import { SEARCH_MORE_FAILURE } from "./support/expectedIssues";
import { expectSingleHeading } from "./support/expectSingleHeading";
import { gotoAndSettle } from "./support/gotoAndSettle";
import { readBox } from "./support/policy/readBox";
import { readStyle } from "./support/policy/readStyle";
import { readHead } from "./support/readHead";
import { readPngSize } from "./support/readPngSize";
import {
	BARE,
	BASE_MONTH_NOTICE,
	FIRST_BUILDING,
	HOME_TITLE,
	KEYWORD,
	MISSING_NOTICE,
	NO_NAME,
	NO_NEW_JEONSE,
	NO_RESULT_KEYWORD,
	OTHER_KEYWORD,
	PAGE_SIZE,
	SEARCH_PATH,
	SEARCH_TITLE,
	SECOND_PAGE_FIRST,
	SECOND_PAGE_LAST,
	SITE_DESCRIPTION,
	SITE_NAME,
	TOTAL,
} from "./support/searchFixtures";
import { searchForm } from "./support/searchForm";
import { itemTitled, searchResult } from "./support/searchResult";
import { submitSearch } from "./support/submitSearch";
import { test } from "./support/test";
import { DESKTOP, MOBILE } from "./support/viewports";
import { waitForQuiet } from "./support/waitForQuiet";

const EMPTY_KEYWORDS = [
	{ what: "빈 검색어", value: "" },
	{ what: "공백뿐인 검색어", value: "   " },
];

const SUBMIT_METHODS = [
	{ how: "button", howLabel: "검색 버튼을" },
	{ how: "enter", howLabel: "Enter 키를" },
] as const;

const SCREENS = [
	{ label: "모바일", viewport: MOBILE, layout: "mobile" },
	{ label: "데스크톱", viewport: DESKTOP, layout: "desktop" },
] as const;

for (const { label, viewport, layout } of SCREENS) {
	test.describe(`${label} ${viewport.width}x${viewport.height} light`, () => {
		test.use({ viewport, colorScheme: "light" });

		for (const { what, value } of EMPTY_KEYWORDS) {
			for (const { how, howLabel } of SUBMIT_METHODS) {
				test(`${caseId("S1", 1)} ${label} 홈에서 ${what}로 ${howLabel} 누르면 이동하지 않음`, async ({
					page,
				}) => {
					await gotoAndSettle(page, "/");
					await searchForm(page).input.fill(value);
					await submitSearch(page, how);
					await expect(page).toHaveURL("/");
				});
			}
		}

		for (const { how, howLabel } of SUBMIT_METHODS) {
			test(`${caseId("S1", 2)} ${label} 홈에서 검색어를 입력하고 ${howLabel} 누르면 검색 결과 경로로 이동함`, async ({
				page,
			}) => {
				await gotoAndSettle(page, "/");
				await searchForm(page).input.fill(KEYWORD);
				await submitSearch(page, how);
				await expect.soft(page).toHaveURL(SEARCH_PATH);
				await expect(searchResult(page, layout).items.first()).toBeVisible();
			});
		}

		test(`${caseId("S1", 4)} ${label} 검색 결과 화면에서 다른 검색어를 입력해 제출하면 그 검색어의 결과로 바뀌고 입력창에 검색어가 남음`, async ({
			page,
		}) => {
			await gotoAndSettle(page, SEARCH_PATH);
			await searchForm(page).input.fill(OTHER_KEYWORD);
			await submitSearch(page, "enter");
			await expect(page).toHaveURL(
				`/search?keyword=${encodeURIComponent(OTHER_KEYWORD)}`,
			);
			await expect(searchForm(page).input).toHaveValue(OTHER_KEYWORD);
			await expect(searchResult(page, layout).items.first()).toBeVisible();
		});

		test(`${caseId("S1", 5)} ${label} 일치하는 건물이 없는 검색어를 제출하면 결과 목록 대신 찾을 수 없다는 안내가 나옴`, async ({
			page,
		}) => {
			await gotoAndSettle(page, "/");
			await searchForm(page).input.fill(NO_RESULT_KEYWORD);
			await submitSearch(page, "enter");
			await expect(page).toHaveURL(
				`/search?keyword=${encodeURIComponent(NO_RESULT_KEYWORD)}`,
			);
			await expect(
				page.getByTestId(`no-result-${layout}`).getByText("찾을 수 없어요"),
			).toBeVisible();
			await expect(searchResult(page, layout).items).toHaveCount(0);
		});

		for (const { how, howLabel } of SUBMIT_METHODS) {
			test(`${caseId("S1", 3)} ${label} 검색 결과 화면에서 입력을 비우고 ${howLabel} 누르면 이동하지 않음`, async ({
				page,
			}) => {
				await gotoAndSettle(page, SEARCH_PATH);
				await searchForm(page).input.fill("");
				await submitSearch(page, how);
				await expect(page).toHaveURL(SEARCH_PATH);
				await expect(searchResult(page, layout).items.first()).toBeVisible();
			});
		}

		test(`${caseId("S1", 6)} ${label} 검색어가 2자 미만이면 검색창 아래에 "검색어를 2자 이상 입력해 주세요"가 나오고 결과 목록은 없음`, async ({
			page,
		}) => {
			await gotoAndSettle(page, "/");
			await searchForm(page).input.fill("망");
			await submitSearch(page, "enter");
			await expect(page).toHaveURL(
				`/search?keyword=${encodeURIComponent("망")}`,
			);
			const { form, input } = searchForm(page);
			await expect(
				form
					.getByText("검색어를 2자 이상 입력해 주세요")
					.filter({ visible: true }),
			).toBeVisible();
			await expect(input).toHaveValue("망");
			await expect(searchResult(page, layout).items).toHaveCount(0);
		});

		test(`${caseId("S1", 7)} ${label} 결과가 없으면 "해당 주소의 연립, 다세대 건물을 찾을 수 없어요"와 "아파트, 오피스텔은 제공하지 않아요"가 나옴`, async ({
			page,
		}) => {
			await gotoAndSettle(
				page,
				`/search?keyword=${encodeURIComponent(NO_RESULT_KEYWORD)}`,
			);
			const notice = page.getByTestId(`no-result-${layout}`);
			await expect(notice).toContainText("해당 주소의 연립, 다세대 건물을");
			await expect(notice).toContainText("찾을 수 없어요");
			await expect(
				notice.getByText("아파트, 오피스텔은 제공하지 않아요", { exact: true }),
			).toBeVisible();
		});

		test(`${caseId("S1", 8)} ${label} 최근 12개월 신규 전세가 없는 건물 행에는 "${layout === "mobile" ? "최근 12개월 신규 전세 없음" : "최근 12개월 없음"}"이 나옴`, async ({
			page,
		}) => {
			await gotoAndSettle(page, SEARCH_PATH);
			const row = itemTitled(searchResult(page, layout).items, NO_NEW_JEONSE);
			await expect(row).toHaveCount(1);
			await expect(
				row.getByText(
					layout === "mobile"
						? "최근 12개월 신규 전세 없음"
						: "최근 12개월 없음",
					{ exact: true },
				),
			).toBeVisible();
		});

		test(`${caseId("S1", 9)} ${label} 검색 결과의 "홈으로" 링크는 ${layout === "mobile" ? "모바일에 없음" : "제목 패널 위에 있고 누르면 홈으로 이동함"}`, async ({
			page,
		}) => {
			await gotoAndSettle(page, SEARCH_PATH);
			const home = page.getByRole("link", { name: "홈으로", exact: true });
			if (layout === "mobile") {
				await expect(home).toHaveCount(0);
				return;
			}
			await expect(home).toBeVisible();
			await expect(home).toHaveAttribute("href", "/");
			const homeBox = await readBox(home);
			const titleBox = await readBox(page.getByRole("heading", { level: 1 }));
			expect(homeBox.y + homeBox.height, "제목 패널 위").toBeLessThanOrEqual(
				titleBox.y,
			);
			await home.click();
			await expect(page).toHaveURL("/");
		});

		test(`${caseId("S1", 10)} ${label} 기준일 안내는 ${layout === "mobile" ? "검색창 아래 결과 목록 위에 놓임" : "제목 패널 안 제목 오른쪽 검색창 위에 놓임"}`, async ({
			page,
		}) => {
			await gotoAndSettle(page, SEARCH_PATH);
			const notice = page.getByTestId(
				layout === "mobile"
					? "search-mobile-base-month-mobile"
					: "search-panel-base-month-desktop",
			);
			await expect(notice).toContainText(BASE_MONTH_NOTICE);
			await expect(notice).toContainText(MISSING_NOTICE);
			const noticeBox = await readBox(notice);
			const inputBox = await readBox(searchForm(page).input);
			if (layout === "mobile") {
				const firstBox = await readBox(searchResult(page, layout).items);
				expect
					.soft(noticeBox.y, "검색창 아래")
					.toBeGreaterThanOrEqual(inputBox.y + inputBox.height);
				expect
					.soft(noticeBox.y + noticeBox.height, "결과 목록 위")
					.toBeLessThanOrEqual(firstBox.y);
				return;
			}
			const titleBox = await readBox(page.getByRole("heading", { level: 1 }));
			expect
				.soft(noticeBox.x, "제목 오른쪽")
				.toBeGreaterThanOrEqual(titleBox.x + titleBox.width);
			expect
				.soft(noticeBox.y + noticeBox.height, "검색창 위")
				.toBeLessThanOrEqual(inputBox.y);
		});

		test(`${caseId("S1", 11)} ${label} 검색 전 홈에서는 안내 카드에 기준일이 나옴`, async ({
			page,
		}) => {
			await gotoAndSettle(page, "/");
			const guide = page.getByTestId(`search-guide-${layout}`);
			await expect(guide).toContainText(BASE_MONTH_NOTICE);
			await expect(guide).toContainText(MISSING_NOTICE);
		});

		test(`${caseId("S1", 12)} ${label} 결과가 없을 때 기준일 안내는 ${layout === "mobile" ? "모바일에 나오지 않음" : "데스크톱 제목 패널에 나옴"}`, async ({
			page,
		}) => {
			await gotoAndSettle(
				page,
				`/search?keyword=${encodeURIComponent(NO_RESULT_KEYWORD)}`,
			);
			if (layout === "mobile") {
				await expect(
					page.getByText(BASE_MONTH_NOTICE).filter({ visible: true }),
				).toHaveCount(0);
				await expect(
					page.getByText(MISSING_NOTICE).filter({ visible: true }),
				).toHaveCount(0);
				return;
			}
			const notice = page.getByTestId("search-panel-base-month-desktop");
			await expect(notice).toContainText(BASE_MONTH_NOTICE);
			await expect(notice).toContainText(MISSING_NOTICE);
		});

		// <head> 확인은 화면 크기와 상관없으므로 모바일에서만 돌림
		if (layout === "mobile") {
			test(`${caseId("M1", 1)} ${label} 홈의 제목은 집씨이고 설명, OG, 트위터 태그가 있음`, async ({
				page,
			}) => {
				await gotoAndSettle(page, "/");
				const head = await readHead(page);
				expect.soft(head.title, "title").toBe(SITE_NAME);
				expect.soft(head.description, "description").toBe(SITE_DESCRIPTION);
				expect.soft(head.ogTitle, "og:title").toBe(SITE_NAME);
				expect
					.soft(head.ogDescription, "og:description")
					.toBe(SITE_DESCRIPTION);
				expect.soft(head.ogSiteName, "og:site_name").toBe(SITE_NAME);
				expect.soft(head.ogLocale, "og:locale").toBe("ko_KR");
				expect.soft(head.ogType, "og:type").toBe("website");
				expect.soft(head.ogImageWidth, "og:image:width").toBe("1200");
				expect.soft(head.ogImageHeight, "og:image:height").toBe("630");
				expect.soft(head.ogImageAlt, "og:image:alt").toBe(SITE_NAME);
				expect
					.soft(head.twitterCard, "twitter:card")
					.toBe("summary_large_image");
				expect
					.soft(head.twitterImage, "twitter:image가 og:image와 같음")
					.toBe(head.ogImage);
			});

			test(`${caseId("M1", 2)} ${label} 검색 결과의 제목은 "망원동 검색 결과 | 집씨"이고 OG 제목과 이미지가 같이 있음`, async ({
				page,
			}) => {
				await gotoAndSettle(page, SEARCH_PATH);
				const head = await readHead(page);
				expect.soft(head.title, "title").toBe(SEARCH_TITLE);
				expect.soft(head.ogTitle, "og:title").toBe(SEARCH_TITLE);
				expect.soft(head.ogSiteName, "og:site_name").toBe(SITE_NAME);
				expect.soft(head.ogLocale, "og:locale").toBe("ko_KR");
				expect.soft(head.ogType, "og:type").toBe("website");
				expect
					.soft(head.ogDescription, "og:description")
					.toBe(SITE_DESCRIPTION);
				expect.soft(head.ogImageWidth, "og:image:width").toBe("1200");
				expect
					.soft(head.twitterCard, "twitter:card")
					.toBe("summary_large_image");
				expect
					.soft(head.twitterImage, "twitter:image가 og:image와 같음")
					.toBe(head.ogImage);
			});
		}
	});
}

test.describe(`모바일 ${MOBILE.width}x${MOBILE.height} light 아이콘`, () => {
	test.use({ viewport: MOBILE, colorScheme: "light" });

	test(`${caseId("M1", 3)} 아이콘 링크는 icon.svg(image/svg+xml)와 apple-touch-icon(180x180 png)이고 모두 200으로 열림`, async ({
		page,
	}) => {
		await gotoAndSettle(page, "/");
		const head = await readHead(page);
		expect
			.soft((head.icon?.href ?? "").split("?")[0], "icon 경로")
			.toBe("/icon.svg");
		expect.soft(head.icon?.type, "icon type").toBe("image/svg+xml");
		expect
			.soft((head.appleIcon?.href ?? "").split("?")[0], "apple-touch-icon 경로")
			.toBe("/apple-icon.png");
		expect
			.soft(head.appleIcon?.sizes, "apple-touch-icon sizes")
			.toBe("180x180");

		expect(head.icon?.href, "icon 링크가 있음").toBeTruthy();
		expect(head.appleIcon?.href, "apple-touch-icon 링크가 있음").toBeTruthy();
		const icon = await page.request.get(head.icon?.href ?? "");
		expect.soft(icon.status(), "icon status").toBe(200);
		expect
			.soft(icon.headers()["content-type"], "icon content-type")
			.toBe("image/svg+xml");
		const apple = await page.request.get(head.appleIcon?.href ?? "");
		expect.soft(apple.status(), "apple-icon status").toBe(200);
		expect
			.soft(apple.headers()["content-type"], "apple-icon content-type")
			.toBe("image/png");
		expect
			.soft(readPngSize(await apple.body()), "apple-icon 크기")
			.toEqual({ width: 180, height: 180 });
	});

	test(`${caseId("M1", 4)} og:image는 절대 주소이고 1200x630 png로 200 열림(홈, 검색 결과 모두)`, async ({
		page,
	}) => {
		for (const path of ["/", SEARCH_PATH]) {
			await gotoAndSettle(page, path);
			const head = await readHead(page);
			expect
				.soft(
					/^https?:\/\//.test(head.ogImage ?? ""),
					`${path} og:image 절대 주소`,
				)
				.toBe(true);
			const response = await page.request.get(head.ogImage ?? "");
			expect.soft(response.status(), `${path} og:image status`).toBe(200);
			expect
				.soft(
					response.headers()["content-type"],
					`${path} og:image content-type`,
				)
				.toBe("image/png");
			expect
				.soft(readPngSize(await response.body()), `${path} og:image 크기`)
				.toEqual({ width: 1200, height: 630 });
		}
	});

	test(`${caseId("M1", 5)} 홈에 매니페스트 링크가 있고 이름, 시작 경로, 표시 방식, 색, 언어가 정해진 값으로 200 열림`, async ({
		page,
	}) => {
		await gotoAndSettle(page, "/");
		const head = await readHead(page);
		expect(head.manifest?.href, "manifest 링크가 있음").toBeTruthy();
		const response = await page.request.get(head.manifest?.href ?? "");
		expect.soft(response.status(), "manifest status").toBe(200);
		const body = await response.json();
		expect.soft(body.name, "name").toBe(SITE_NAME);
		expect.soft(body.short_name, "short_name").toBe(SITE_NAME);
		expect.soft(body.description, "description").toBe(SITE_DESCRIPTION);
		expect.soft(body.start_url, "start_url").toBe("/");
		expect.soft(body.display, "display").toBe("standalone");
		expect.soft(body.background_color, "background_color").toBe("#ffffff");
		expect.soft(body.theme_color, "theme_color").toBe("#217CF9");
		expect.soft(body.lang, "lang").toBe("ko");
		expect
			.soft(
				body.icons.map(
					(icon: { sizes: string; purpose: string }) =>
						`${icon.sizes} ${icon.purpose}`,
				),
				"icons",
			)
			.toEqual(["192x192 any", "512x512 any", "512x512 maskable"]);
	});

	test(`${caseId("M1", 6)} 매니페스트의 아이콘 세 개가 각자 크기의 png로 200 열림`, async ({
		page,
	}) => {
		await gotoAndSettle(page, "/");
		const head = await readHead(page);
		const manifest = await (
			await page.request.get(head.manifest?.href ?? "")
		).json();
		expect(manifest.icons, "아이콘 수").toHaveLength(3);
		for (const icon of manifest.icons as { src: string; sizes: string }[]) {
			const response = await page.request.get(icon.src);
			expect.soft(response.status(), `${icon.src} status`).toBe(200);
			expect
				.soft(response.headers()["content-type"], `${icon.src} content-type`)
				.toBe("image/png");
			const size = Number(icon.sizes.split("x")[0]);
			expect
				.soft(readPngSize(await response.body()), `${icon.src} 크기`)
				.toEqual({ width: size, height: size });
		}
	});

	test(`${caseId("M1", 8)} 홈의 대표 주소와 og:url은 사이트 주소이고 각각 하나뿐임`, async ({
		page,
		baseURL,
	}) => {
		await gotoAndSettle(page, "/");
		const head = await readHead(page);
		// Next가 홈 주소는 끝의 /를 빼고 내보냄
		expect.soft(head.canonical, "canonical").toBe(baseURL);
		expect.soft(head.canonicalCount, "canonical 개수").toBe(1);
		expect.soft(head.ogUrl, "og:url").toBe(baseURL);
		expect.soft(head.ogUrlCount, "og:url 개수").toBe(1);
	});

	test(`${caseId("M1", 9)} 검색 결과에는 대표 주소가 없고 og:url은 검색어를 넣은 절대 주소임(공백이 붙은 검색어는 다듬어서 넣음)`, async ({
		page,
		baseURL,
	}) => {
		const encoded = encodeURIComponent(KEYWORD);
		for (const query of [encoded, `%20${encoded}%20`]) {
			await gotoAndSettle(page, `/search?keyword=${query}`);
			const head = await readHead(page);
			expect.soft(head.canonicalCount, `${query} canonical 개수`).toBe(0);
			expect
				.soft(head.ogUrl, `${query} og:url`)
				.toBe(`${baseURL}/search?keyword=${encoded}`);
			expect.soft(head.ogUrlCount, `${query} og:url 개수`).toBe(1);
		}
	});

	test(`${caseId("M1", 10)} 검색 결과의 robots 메타 태그는 하나이고 noindex, follow이며 홈에는 없음`, async ({
		page,
	}) => {
		await gotoAndSettle(page, `/search?keyword=${encodeURIComponent(KEYWORD)}`);
		const search = await readHead(page);
		expect.soft(search.robots, "검색 결과 robots").toBe("noindex, follow");
		expect.soft(search.robotsCount, "검색 결과 robots 개수").toBe(1);

		await gotoAndSettle(page, "/");
		const home = await readHead(page);
		expect.soft(home.robotsCount, "홈 robots 개수").toBe(0);
	});

	test(`${caseId("M1", 11)} robots.txt는 200 text/plain이고 모든 크롤러와 AI 크롤러 네 개 허용과 사이트맵 절대 주소뿐임`, async ({
		page,
		baseURL,
	}) => {
		const response = await page.request.get("/robots.txt");
		expect.soft(response.status(), "status").toBe(200);
		expect
			.soft(response.headers()["content-type"], "content-type")
			.toContain("text/plain");
		expect
			.soft((await response.text()).trim().split("\n"), "줄")
			.toEqual([
				"User-Agent: *",
				"Allow: /",
				"",
				"User-Agent: GPTBot",
				"User-Agent: ClaudeBot",
				"User-Agent: Google-Extended",
				"User-Agent: PerplexityBot",
				"Allow: /",
				"",
				`Sitemap: ${baseURL}/sitemap.xml`,
			]);
	});

	test(`${caseId("M1", 12)} sitemap.xml은 200 xml이고 홈과 데이터 출처의 절대 주소만 있음`, async ({
		page,
		baseURL,
	}) => {
		const response = await page.request.get("/sitemap.xml");
		expect.soft(response.status(), "status").toBe(200);
		expect
			.soft(response.headers()["content-type"], "content-type")
			.toContain("xml");
		const body = await response.text();
		expect
			.soft(
				[...body.matchAll(/<loc>(.*?)<\/loc>/g)].map((match) => match[1]),
				"loc",
			)
			.toEqual([`${baseURL}/`, `${baseURL}/policies/data-sources`]);
		expect
			.soft(body, "수정일, 갱신 주기, 우선순위 없음")
			.not.toMatch(/lastmod|changefreq|priority/);
	});

	test(`${caseId("M1", 13)} 홈에는 ld+json script가 하나이고 WebSite와 SearchAction 값이 정해진 대로이며 다른 페이지에는 없음`, async ({
		page,
		baseURL,
	}) => {
		const readJsonLd = () =>
			page.evaluate(() =>
				[
					...document.querySelectorAll('script[type="application/ld+json"]'),
				].map((script) => script.textContent ?? ""),
			);

		await gotoAndSettle(page, "/");
		const home = await readJsonLd();
		expect.soft(home, "홈 ld+json 개수").toHaveLength(1);
		expect.soft(JSON.parse(home[0] ?? "null"), "홈 ld+json").toEqual({
			"@context": "https://schema.org",
			"@type": "WebSite",
			name: SITE_NAME,
			url: `${baseURL}/`,
			description: SITE_DESCRIPTION,
			inLanguage: "ko",
			potentialAction: {
				"@type": "SearchAction",
				target: {
					"@type": "EntryPoint",
					urlTemplate: `${baseURL}/search?keyword={search_term_string}`,
				},
				"query-input": "required name=search_term_string",
			},
		});

		for (const path of [
			SEARCH_PATH,
			buildingPath(1),
			"/policies/data-sources",
		]) {
			await gotoAndSettle(page, path);
			expect.soft(await readJsonLd(), `${path} ld+json`).toEqual([]);
		}
	});

	test(`${caseId("M1", 14)} llms.txt는 200 text/plain이고 이름, 설명, 홈과 데이터 출처의 절대 주소 링크뿐임`, async ({
		page,
		baseURL,
	}) => {
		const response = await page.request.get("/llms.txt");
		expect.soft(response.status(), "status").toBe(200);
		expect
			.soft(response.headers()["content-type"], "content-type")
			.toBe("text/plain; charset=utf-8");
		expect
			.soft(await response.text(), "본문")
			.toBe(
				[
					`# ${SITE_NAME}`,
					"",
					`> ${SITE_DESCRIPTION}`,
					"",
					"## 페이지",
					"",
					`- [${SITE_NAME}](${baseURL}/)`,
					`- [데이터 출처](${baseURL}/policies/data-sources)`,
					"",
				].join("\n"),
			);
	});

	test(`${caseId("M1", 7)} 홈과 검색 결과에 theme-color 메타 태그가 #217CF9로 있음`, async ({
		page,
	}) => {
		for (const path of ["/", SEARCH_PATH]) {
			await gotoAndSettle(page, path);
			const head = await readHead(page);
			expect.soft(head.theme, `${path} theme-color`).toBe("#217CF9");
		}
	});
});

// M1-15 h1은 모바일과 데스크톱 레이아웃을 모두 그려도 DOM과 서버 HTML에 하나뿐임
// 모바일 검색 결과는 검색창이 헤더에 있어 설계상 제목 줄이 숨겨지므로 보임과 접근성 트리 확인을 건너뜀
for (const { label, viewport, layout } of SCREENS) {
	test.describe(`${label} ${viewport.width}x${viewport.height} light h1`, () => {
		test.use({ viewport, colorScheme: "light" });

		for (const path of ["/", SEARCH_PATH]) {
			test(`${caseId("M1", 15)} ${label} ${path}의 h1은 DOM과 서버 HTML에 하나뿐이고 글자는 ${HOME_TITLE}임`, async ({
				page,
			}) => {
				await expectSingleHeading(page, path, HOME_TITLE, {
					checksVisible: path === "/" || layout === "desktop",
				});
			});
		}
	});
}

// 검색 결과 더 보기와 주소 줄. 기대값은 2026-11-14 오류와 페이지 나눔 설계 5절, 6절과 캔버스 보드 S1P*에서 가져옴
// 목업은 "망원동"에 47건(번호 1, 2, 4~48)이 걸려 20건, 20건, 7건으로 나뉨. 번호 35는 건물명이 없음
const MORE_LAYOUTS = [
	{ label: "모바일", viewport: MOBILE, layout: "mobile" },
	{ label: "데스크톱", viewport: DESKTOP, layout: "desktop" },
] as const;
const SEARCH_API = "**/api/buildings/search*";

for (const { label, viewport, layout } of MORE_LAYOUTS) {
	test.describe(`${label} ${viewport.width}x${viewport.height} light 더 보기`, () => {
		test.use({ viewport, colorScheme: "light" });

		test(`${caseId("S1P", 1)} ${label} 처음에는 20건과 더 보기 버튼이 있고 목록 끝 아래에 놓임`, async ({
			page,
		}) => {
			await gotoAndSettle(page, SEARCH_PATH);
			const { items, moreButton } = searchResult(page, layout);
			await expect(items).toHaveCount(PAGE_SIZE);
			await expect(moreButton).toBeVisible();
			const lastBox = await items.last().boundingBox();
			const buttonBox = await moreButton.boundingBox();
			expect
				.soft(buttonBox?.y ?? 0)
				.toBeGreaterThan((lastBox?.y ?? 0) + (lastBox?.height ?? 0));
		});

		test(`${caseId("S1P", 2)} ${label} 더 보기를 누르면 둘째 페이지 20건이 첫 페이지 뒤에 겹치지 않게 붙고 주소는 그대로임`, async ({
			page,
		}) => {
			await gotoAndSettle(page, SEARCH_PATH);
			const { items, moreButton } = searchResult(page, layout);
			await expect(itemTitled(items, FIRST_BUILDING)).toHaveCount(1);
			await expect(itemTitled(items, SECOND_PAGE_FIRST)).toHaveCount(0);
			await moreButton.click();
			await expect(items).toHaveCount(PAGE_SIZE * 2);
			await expect(itemTitled(items, FIRST_BUILDING)).toHaveCount(1);
			await expect(items.first()).toContainText(FIRST_BUILDING);
			await expect(items.nth(PAGE_SIZE)).toContainText(SECOND_PAGE_FIRST);
			await expect(items.last()).toContainText(SECOND_PAGE_LAST);
			await expect(page).toHaveURL(SEARCH_PATH);
			await expect(moreButton).toBeVisible();
		});

		test(`${caseId("S1P", 3)} ${label} 새로 붙은 첫 건물 링크로 포커스가 옮겨지고 "20건을 더 불러왔어요"를 알림`, async ({
			page,
		}) => {
			await gotoAndSettle(page, SEARCH_PATH);
			const { items, moreButton, announcement } = searchResult(page, layout);
			await moreButton.click();
			await expect(items).toHaveCount(PAGE_SIZE * 2);
			await expect(
				items.nth(PAGE_SIZE).getByRole("link").first(),
			).toBeFocused();
			await expect(announcement).toHaveText(`${PAGE_SIZE}건을 더 불러왔어요`);
			await expect(announcement).toHaveAttribute("aria-live", "polite");
		});

		test(`${caseId("S1P", 4)} ${label} 마지막 페이지는 8건이 붙고 버튼이 사라지며 8건을 알림`, async ({
			page,
		}) => {
			await gotoAndSettle(page, SEARCH_PATH);
			const { items, moreButton, announcement } = searchResult(page, layout);
			await moreButton.click();
			await expect(items).toHaveCount(PAGE_SIZE * 2);
			await moreButton.click();
			await expect(items).toHaveCount(TOTAL);
			await expect(moreButton).toHaveCount(0);
			await expect(announcement).toHaveText(
				`${TOTAL - PAGE_SIZE * 2}건을 더 불러왔어요`,
			);
		});

		test(`${caseId("S1P", 5)} ${label} 불러오는 중에는 버튼이 비활성화되고 aria-busy와 "불러오는 중" 글자가 있음`, async ({
			page,
		}) => {
			await gotoAndSettle(page, SEARCH_PATH);
			let release: () => void = () => {};
			const gate = new Promise<void>((resolve) => {
				release = resolve;
			});
			await page.route(SEARCH_API, async (route) => {
				await gate;
				await route.continue();
			});
			const { items, moreButton, loadingButton } = searchResult(page, layout);
			await moreButton.click();
			await expect(loadingButton).toBeDisabled();
			await expect(loadingButton).toHaveAttribute("aria-busy", "true");
			await expect(moreButton).toHaveCount(0);
			release();
			await expect(items).toHaveCount(PAGE_SIZE * 2);
			await expect(loadingButton).toHaveCount(0);
		});

		test(`${caseId("S1P", 6)} ${label} 불러오기에 실패하면 오류 띠가 나오고 목록은 그대로이며 다시 시도하면 붙음`, async ({
			page,
			allowedIssues,
		}) => {
			await gotoAndSettle(page, SEARCH_PATH);
			let failures = 1;
			allowedIssues.push(...SEARCH_MORE_FAILURE);
			await page.route(SEARCH_API, async (route) => {
				if (failures > 0) {
					failures -= 1;
					await route.fulfill({ status: 500, body: "x" });
					return;
				}
				await route.continue();
			});
			const { items, moreButton, errorBand, retryButton } = searchResult(
				page,
				layout,
			);
			await moreButton.click();
			await expect(errorBand).toContainText("일시적인 오류가 발생했어요");
			await expect(retryButton).toBeVisible();
			await expect(items).toHaveCount(PAGE_SIZE);
			await expect(moreButton).toHaveCount(0);
			await retryButton.click();
			await expect(items).toHaveCount(PAGE_SIZE * 2);
			await expect(errorBand).toHaveCount(0);
			await expect(items.nth(PAGE_SIZE)).toContainText(SECOND_PAGE_FIRST);
		});

		test(`${caseId("S1P", 7)} ${label} 응답에 이미 있는 건물이 섞여도 번호로 걸러 한 번만 보임`, async ({
			page,
		}) => {
			await gotoAndSettle(page, SEARCH_PATH);
			await page.route(SEARCH_API, async (route) => {
				const response = await route.fetch();
				const body = await response.json();
				// 첫 페이지에 이미 있는 건물의 id를 둘째 페이지 첫 건물에 씌움
				body.buildings[0] = { ...body.buildings[0], id: "11440-망원동-12-3" };
				await route.fulfill({ response, json: body });
			});
			const { items, moreButton, announcement } = searchResult(page, layout);
			await moreButton.click();
			await expect(items).toHaveCount(PAGE_SIZE * 2 - 1);
			await expect(itemTitled(items, FIRST_BUILDING)).toHaveCount(1);
			await expect(itemTitled(items, SECOND_PAGE_FIRST)).toHaveCount(0);
			await expect(announcement).toHaveText(
				`${PAGE_SIZE - 1}건을 더 불러왔어요`,
			);
		});

		test(`${caseId("S1P", 8)} ${label} 새 검색을 하면 처음 20건부터 다시 시작함`, async ({
			page,
		}) => {
			await gotoAndSettle(page, SEARCH_PATH);
			const { items, moreButton } = searchResult(page, layout);
			await moreButton.click();
			await expect(items).toHaveCount(PAGE_SIZE * 2);
			await searchForm(page).input.fill("망원");
			await submitSearch(page, "enter");
			await expect(page).toHaveURL(/keyword=%EB%A7%9D%EC%9B%90$/);
			await expect(items).toHaveCount(PAGE_SIZE);
			await expect(moreButton).toBeVisible();
		});

		test(`${caseId("S1P", 9)} ${label} 결과가 20건 이하이면 더 보기 버튼이 없음`, async ({
			page,
		}) => {
			await gotoAndSettle(
				page,
				"/search?keyword=%EB%A7%9D%EC%9B%90%EB%B9%8C%EB%9D%BC",
			);
			const { items, moreButton } = searchResult(page, layout);
			await expect(items).toHaveCount(2);
			await expect(moreButton).toHaveCount(0);
		});

		test(`${caseId("S1P", 12)} ${label} 건물명이 없으면 지번이 제목이고 지번 줄이 없음`, async ({
			page,
		}) => {
			await gotoAndSettle(page, SEARCH_PATH);
			const { items, moreButton } = searchResult(page, layout);
			const nameless = itemTitled(items, NO_NAME);
			await expect(nameless).toHaveCount(1);
			await expect(nameless.getByText(NO_NAME, { exact: true })).toHaveCount(1);
			await expect(nameless.getByText("지번", { exact: true })).toHaveCount(0);
			await moreButton.click();
			const bare = itemTitled(items, BARE);
			await expect(bare).toHaveCount(1);
			await expect(bare.getByText(BARE, { exact: true })).toHaveCount(1);
			await expect(bare.getByText("지번", { exact: true })).toHaveCount(0);
		});

		test(`${caseId("S1P", 13)} ${label} 더 보기 버튼은 높이 48, 모서리 12, 글자 15 굵기 700이고 ${layout === "mobile" ? "폭이 열을 꽉 채움" : "폭 240으로 가운데에 놓임"}`, async ({
			page,
		}) => {
			await gotoAndSettle(page, SEARCH_PATH);
			const { root, moreButton } = searchResult(page, layout);
			const box = await moreButton.boundingBox();
			const rootBox = await root.boundingBox();
			const frame = await readStyle(moreButton, [
				"border-top-left-radius",
				"border-top-width",
			]);
			const text = await readStyle(moreButton.getByText("더 보기"), [
				"font-size",
				"font-weight",
			]);
			expect.soft(box?.height).toBe(48);
			expect.soft({ ...frame, ...text }).toEqual({
				"border-top-left-radius": "12px",
				"border-top-width": "1px",
				"font-size": "15px",
				"font-weight": "700",
			});
			if (layout === "mobile") {
				expect.soft(box?.width, "열 폭 390에서 좌우 16").toBe(358);
				expect.soft(box?.x).toBe(16);
				return;
			}
			expect.soft(box?.width).toBe(240);
			const buttonCenter = (box?.x ?? 0) + (box?.width ?? 0) / 2;
			const rootCenter = (rootBox?.x ?? 0) + (rootBox?.width ?? 0) / 2;
			expect.soft(Math.abs(buttonCenter - rootCenter)).toBeLessThanOrEqual(1);
		});

		test(`${caseId("S1P", 14)} ${label} 오류 띠는 모서리 14이고 ${layout === "mobile" ? "글자 아래에 버튼이 놓임" : "글자 오른쪽에 버튼이 놓임"}`, async ({
			page,
			allowedIssues,
		}) => {
			allowedIssues.push(...SEARCH_MORE_FAILURE);
			await gotoAndSettle(page, SEARCH_PATH);
			await page.route(SEARCH_API, (route) =>
				route.fulfill({ status: 500, body: "x" }),
			);
			const { moreButton, errorBand, retryButton } = searchResult(page, layout);
			await moreButton.click();
			await expect(errorBand).toBeVisible();
			expect
				.soft(
					(await readStyle(errorBand, ["border-top-left-radius"]))[
						"border-top-left-radius"
					],
				)
				.toBe("14px");
			const textBox = await errorBand
				.getByText("일시적인 오류가 발생했어요")
				.boundingBox();
			const buttonBox = await retryButton.boundingBox();
			expect.soft(buttonBox?.height).toBe(44);
			if (layout === "mobile") {
				expect
					.soft(buttonBox?.y ?? 0)
					.toBeGreaterThan((textBox?.y ?? 0) + (textBox?.height ?? 0));
				return;
			}
			expect
				.soft(buttonBox?.x ?? 0)
				.toBeGreaterThan((textBox?.x ?? 0) + (textBox?.width ?? 0));
		});
	});
}

const IN_PLACE_TITLE = (keyword: string) => `${keyword} 검색 결과 | 집씨`;
const TOO_MANY_REQUESTS = "요청이 많아요. 잠시 후 다시 시도해 주세요";
const TEMPORARY_ERROR = "일시적인 오류가 발생했어요";

for (const { label, viewport, layout } of MORE_LAYOUTS) {
	test.describe(`${label} ${viewport.width}x${viewport.height} light 검색 제자리 조회`, () => {
		test.use({ viewport, colorScheme: "light" });

		test(`${caseId("S37", 1)} ${label} 검색 화면에서 새 검색어를 제출하면 페이지 요청 없이 결과와 주소, 제목이 바뀌고 스크롤이 맨 위로 이동함`, async ({
			page,
		}) => {
			await gotoAndSettle(page, SEARCH_PATH);
			const searchRequests: string[] = [];
			page.on("request", (request) => {
				if (request.url().includes("/api/buildings/search")) {
					searchRequests.push(request.url());
				}
			});
			const pageRequests = countPageRequests(page);
			await page.evaluate(() => window.scrollTo(0, 400));

			await searchForm(page).input.fill(NO_RESULT_KEYWORD);
			await submitSearch(page, "enter");

			await expect(page).toHaveURL(
				`/search?keyword=${encodeURIComponent(NO_RESULT_KEYWORD)}`,
			);
			await expect(page).toHaveTitle(IN_PLACE_TITLE(NO_RESULT_KEYWORD));
			await expect(searchResult(page, layout).root).toHaveCount(0);
			expect(pageRequests()).toBe(0);
			expect(searchRequests).toHaveLength(1);
			expect(searchRequests[0]).toContain("page=0");
			expect(await page.evaluate(() => window.scrollY)).toBe(0);
		});

		test(`${caseId("S37", 2)} ${label} 같은 검색어를 다시 제출하면 기록 항목이 추가되지 않음`, async ({
			page,
		}) => {
			await gotoAndSettle(page, SEARCH_PATH);
			const lengthBefore = await page.evaluate(() => window.history.length);

			await submitSearch(page, "enter");

			expect(await page.evaluate(() => window.history.length)).toBe(
				lengthBefore,
			);
			await expect(page).toHaveURL(SEARCH_PATH);
		});

		test(`${caseId("S37", 3)} ${label} 제출한 요청이 429이면 이전 결과 없이 요청 제한 영역 상태가 되고 다시 시도는 페이지 요청 없이 같은 요청을 보냄`, async ({
			page,
			allowedIssues,
		}) => {
			allowedIssues.push(...SEARCH_MORE_FAILURE);
			await gotoAndSettle(page, SEARCH_PATH);
			let limited = true;
			const searchKeywords: string[] = [];
			await page.route(SEARCH_API, async (route) => {
				searchKeywords.push(
					new URL(route.request().url()).searchParams.get("keyword") ?? "",
				);
				if (limited) {
					await route.fulfill({ status: 429, body: "x" });
					return;
				}
				await route.continue();
			});
			const pageRequests = countPageRequests(page);

			await searchForm(page).input.fill(OTHER_KEYWORD);
			await submitSearch(page, "enter");

			const area = page
				.getByTestId(`partial-status-${layout}`)
				.getByRole("alert");
			await expect(page).toHaveURL(
				`/search?keyword=${encodeURIComponent(OTHER_KEYWORD)}`,
			);
			await expect(page).toHaveTitle(IN_PLACE_TITLE(OTHER_KEYWORD));
			await expect(area).toContainText(TOO_MANY_REQUESTS);
			await expect(searchResult(page, layout).root).toHaveCount(0);
			await expect(page.getByRole("link", { name: "홈으로 가기" })).toHaveCount(
				0,
			);
			await expect(page.getByRole("banner")).toBeVisible();
			await expect(page.getByRole("contentinfo")).toBeVisible();

			limited = false;
			await page.getByRole("button", { name: "다시 시도" }).click();

			await expect(searchResult(page, layout).items.first()).toBeVisible();
			await expect(area).toHaveCount(0);
			expect(searchKeywords).toEqual([OTHER_KEYWORD, OTHER_KEYWORD]);
			expect(pageRequests()).toBe(0);
		});

		test(`${caseId("S37", 4)} ${label} 제출한 요청이 502이면 영역 오류 상태가 되고 다시 시도는 페이지 요청 없이 같은 요청을 보냄`, async ({
			page,
			allowedIssues,
		}) => {
			allowedIssues.push(...SEARCH_MORE_FAILURE);
			await gotoAndSettle(page, SEARCH_PATH);
			await page.route(SEARCH_API, async (route) => {
				await route.fulfill({ status: 502, json: { code: "SEARCH_FAILED" } });
			});
			const pageRequests = countPageRequests(page);

			await searchForm(page).input.fill(OTHER_KEYWORD);
			await submitSearch(page, "enter");
			await expect(
				page.getByTestId(`partial-status-${layout}`).getByRole("alert"),
			).toContainText(TEMPORARY_ERROR);

			const retried = page.waitForRequest(SEARCH_API);
			await page.getByRole("button", { name: "다시 시도" }).click();
			await retried;

			await expect(
				page.getByTestId(`partial-status-${layout}`).getByRole("alert"),
			).toContainText(TEMPORARY_ERROR);
			expect(pageRequests()).toBe(0);
		});

		test(`${caseId("S37", 5)} ${label} 뒤로 가기와 앞으로 가기는 페이지 요청 없이 그 주소의 검색어로 결과와 제목을 바꿈`, async ({
			page,
		}) => {
			await gotoAndSettle(page, SEARCH_PATH);
			const { items } = searchResult(page, layout);
			await searchForm(page).input.fill(NO_RESULT_KEYWORD);
			await submitSearch(page, "enter");
			await expect(page).toHaveTitle(IN_PLACE_TITLE(NO_RESULT_KEYWORD));
			const pageRequests = countPageRequests(page);

			await page.goBack();
			await expect(page).toHaveURL(SEARCH_PATH);
			await expect(page).toHaveTitle(SEARCH_TITLE);
			await expect(items).toHaveCount(PAGE_SIZE);

			await page.goForward();
			await expect(page).toHaveTitle(IN_PLACE_TITLE(NO_RESULT_KEYWORD));
			await expect(items).toHaveCount(0);
			expect(pageRequests()).toBe(0);
		});

		test(`${caseId("S37", 6)} ${label} 뒤로 가기 때 요청이 429이면 영역이 요청 제한 상태가 되고 다시 시도하면 그 주소의 결과로 바뀜`, async ({
			page,
			allowedIssues,
		}) => {
			allowedIssues.push(...SEARCH_MORE_FAILURE);
			await gotoAndSettle(page, SEARCH_PATH);
			await searchForm(page).input.fill(NO_RESULT_KEYWORD);
			await submitSearch(page, "enter");
			let limited = true;
			await page.route(SEARCH_API, async (route) => {
				if (limited) {
					await route.fulfill({ status: 429, body: "x" });
					return;
				}
				await route.continue();
			});
			const pageRequests = countPageRequests(page);

			await page.goBack();
			await expect(
				page.getByTestId(`partial-status-${layout}`).getByRole("alert"),
			).toContainText(TOO_MANY_REQUESTS);

			limited = false;
			await page.getByRole("button", { name: "다시 시도" }).click();
			await expect(searchResult(page, layout).items).toHaveCount(PAGE_SIZE);
			await expect(page).toHaveTitle(SEARCH_TITLE);
			expect(pageRequests()).toBe(0);
		});

		test(`${caseId("S37", 7)} ${label} 검색을 연달아 제출하고 첫 응답이 늦게 도착해도 마지막 요청의 결과와 주소, 제목을 유지함`, async ({
			page,
		}) => {
			await gotoAndSettle(page, SEARCH_PATH);
			let release: () => void = () => undefined;
			const gate = new Promise<void>((resolve) => {
				release = resolve;
			});
			let calls = 0;
			await page.route(SEARCH_API, async (route) => {
				calls += 1;
				if (calls === 1) {
					await gate;
					await route.continue().catch(() => undefined);
					return;
				}
				await route.continue();
			});

			await searchForm(page).input.fill(OTHER_KEYWORD);
			await searchForm(page).input.press("Enter");
			await searchForm(page).input.fill(NO_RESULT_KEYWORD);
			await searchForm(page).input.press("Enter");
			await expect(page).toHaveTitle(IN_PLACE_TITLE(NO_RESULT_KEYWORD));
			await expect(searchResult(page, layout).root).toHaveCount(0);

			release();
			await waitForQuiet(page);

			await expect(searchResult(page, layout).root).toHaveCount(0);
			await expect(page).toHaveURL(
				`/search?keyword=${encodeURIComponent(NO_RESULT_KEYWORD)}`,
			);
			await expect(page).toHaveTitle(IN_PLACE_TITLE(NO_RESULT_KEYWORD));
		});

		test(`${caseId("S37", 8)} ${label} 홈 검색창 제출은 검색 화면으로 이동함`, async ({
			page,
		}) => {
			await gotoAndSettle(page, "/");
			await searchForm(page).input.fill(KEYWORD);
			await submitSearch(page, "enter");

			await expect(page).toHaveURL(SEARCH_PATH);
			await expect(searchResult(page, layout).items.first()).toBeVisible();
		});

		test(`${caseId("S37", 9)} ${label} 제자리 조회한 검색어의 건물 상세를 열었다가 뒤로 가면 그 검색어의 결과와 제목이 복원됨`, async ({
			page,
		}) => {
			await gotoAndSettle(page, SEARCH_PATH);
			await searchForm(page).input.fill(OTHER_KEYWORD);
			await submitSearch(page, "enter");
			const { items } = searchResult(page, layout);
			await expect(items.first()).toBeVisible();
			await expect(page).toHaveTitle(IN_PLACE_TITLE(OTHER_KEYWORD));

			await items.first().getByRole("link").first().click();
			await expect(page).toHaveURL(/\/buildings\//);

			await page.goBack();
			await expect(page).toHaveURL(
				`/search?keyword=${encodeURIComponent(OTHER_KEYWORD)}`,
			);
			await expect(page).toHaveTitle(IN_PLACE_TITLE(OTHER_KEYWORD));
			await expect(searchForm(page).input).toHaveValue(OTHER_KEYWORD);
			await expect(items.first()).toBeVisible();
		});

		test(`${caseId("S37", 11)} ${label} 제자리 검색 제출과 뒤로 가기, 앞으로 가기에서는 화면 전환 로딩이 나타나지 않음`, async ({
			page,
		}) => {
			await gotoAndSettle(page, SEARCH_PATH);
			await page.evaluate(() => {
				const observer = new MutationObserver(() => {
					if (document.querySelector('[data-testid="search-route-loading"]')) {
						document.body.dataset.routeLoadingSeen = "true";
					}
				});
				observer.observe(document.body, { childList: true, subtree: true });
			});

			await searchForm(page).input.fill(NO_RESULT_KEYWORD);
			await submitSearch(page, "enter");
			await expect(page).toHaveTitle(IN_PLACE_TITLE(NO_RESULT_KEYWORD));
			await page.goBack();
			await expect(page).toHaveTitle(SEARCH_TITLE);
			await page.goForward();
			await expect(page).toHaveTitle(IN_PLACE_TITLE(NO_RESULT_KEYWORD));

			await expect(page.locator("body")).not.toHaveAttribute(
				"data-route-loading-seen",
				"true",
			);
		});

		test(`${caseId("S37", 12)} ${label} 홈에서 검색을 제출하면 응답 전까지 검색 화면 스켈레톤이 보이고 뒤로 가면 사라짐`, async ({
			page,
		}) => {
			await gotoAndSettle(page, "/me");
			await gotoAndSettle(page, "/");
			let release = () => {};
			const released = new Promise<void>((resolve) => {
				release = resolve;
			});
			await page.route(/\/search\?/, async (route) => {
				await released;
				await route.continue().catch(() => {});
			});

			const { input } = searchForm(page);
			await input.fill(NO_RESULT_KEYWORD);
			await input.press("Enter");
			await expect(page.getByTestId("search-route-loading")).toBeVisible();

			await page.goBack();
			await expect(page.getByTestId("route-pending")).toHaveCount(0);
			release();
		});

		test(`${caseId("S37", 13)} ${label} 건물 상세 링크를 누르면 응답 전까지 스켈레톤이 보이고 보조 키 클릭에는 나타나지 않음`, async ({
			page,
		}) => {
			await gotoAndSettle(page, SEARCH_PATH);
			let release = () => {};
			const released = new Promise<void>((resolve) => {
				release = resolve;
			});
			await page.route(/\/buildings\//, async (route) => {
				await released;
				await route.continue().catch(() => {});
			});
			const link = page.locator('a[href^="/buildings/"]:visible').first();

			await link.click({ modifiers: ["ControlOrMeta"] });
			await expect(page.getByTestId("route-pending")).toHaveCount(0);

			await link.click();
			await expect(page.getByTestId("building-route-loading")).toBeVisible();
			release();
			await expect(page.getByTestId("route-pending")).toHaveCount(0);
		});

		test(`${caseId("S37", 14)} ${label} 건물 상세 대기 화면의 뒤로 가기는 출발한 검색 결과에 남음`, async ({
			page,
		}) => {
			test.skip(
				viewport !== MOBILE,
				"대기 화면의 뒤로 가기 버튼은 모바일 헤더에만 있음",
			);
			await gotoAndSettle(page, "/");
			await gotoAndSettle(page, SEARCH_PATH);
			let release = () => {};
			const released = new Promise<void>((resolve) => {
				release = resolve;
			});
			await page.route(/\/buildings\//, async (route) => {
				await released;
				await route.continue().catch(() => {});
			});
			await page.locator('a[href^="/buildings/"]:visible').first().click();

			await page
				.getByTestId("route-pending")
				.getByRole("button", { name: "뒤로 가기" })
				.click();

			await expect(page.getByTestId("route-pending")).toHaveCount(0);
			release();
			await waitForQuiet(page);
			await expect(page).toHaveURL(/\/search\?/);
		});

		test(`${caseId("S37", 10)} ${label} 건물 상세에서 뒤로 가 주소의 검색어로 다시 조회하는 동안 이전 결과 대신 스켈레톤을 보여 주고 응답이 오면 결과로 바뀜`, async ({
			page,
		}) => {
			await gotoAndSettle(page, SEARCH_PATH);
			await searchForm(page).input.fill(OTHER_KEYWORD);
			await submitSearch(page, "enter");
			const { items, root } = searchResult(page, layout);
			await expect(items.first()).toBeVisible();
			await items.first().getByRole("link").first().click();
			await expect(page).toHaveURL(/\/buildings\//);
			let release: () => void = () => undefined;
			const gate = new Promise<void>((resolve) => {
				release = resolve;
			});
			await page.route(SEARCH_API, async (route) => {
				await gate;
				await route.continue().catch(() => undefined);
			});

			await page.goBack();
			await expect(page).toHaveURL(
				`/search?keyword=${encodeURIComponent(OTHER_KEYWORD)}`,
			);
			await expect(page.getByTestId("result-skeleton")).toBeVisible();
			await expect(root).toHaveCount(0);

			release();
			await waitForQuiet(page);

			await expect(page.getByTestId("result-skeleton")).toHaveCount(0);
			await expect(items.first()).toBeVisible();
		});
	});
}
