// PRD 1절 표시 원칙 UI TC
// 기대값: PRD 표시 원칙 표의 "판단 금지" 행. "판단이나 결론을 나타내는 문구를 쓰지 않음 (적정, 위험, 이내, 가능 등)"
// 1단계 화면(홈, 검색 결과, 검색 결과 없음, 건물 상세, 데이터 출처, 404)에 보이는 글자에 이 판단 문구가 없는지 확인함

import { expect } from "@playwright/test";
import { buildingPath } from "./support/buildingId";
import { caseId } from "./support/caseId";
import { NOT_FOUND_PAGE } from "./support/expectedIssues";
import { gotoAndSettle } from "./support/gotoAndSettle";
import { NO_RESULT_KEYWORD, SEARCH_PATH } from "./support/searchFixtures";
import { test } from "./support/test";
import { DESKTOP, MOBILE } from "./support/viewports";

const JUDGMENT_WORDS = ["적정", "위험", "이내", "가능"];

const PAGES = [
	{ name: "홈", path: "/" },
	{ name: "검색 결과", path: SEARCH_PATH },
	{
		name: "검색 결과 없음",
		path: `/search?keyword=${encodeURIComponent(NO_RESULT_KEYWORD)}`,
	},
	{ name: "건물 상세 id 1 전세", path: buildingPath(1) },
	{ name: "건물 상세 id 1 월세", path: `${buildingPath(1)}?type=wolse` },
	{ name: "건물 상세 id 2 0건", path: buildingPath(2) },
	{ name: "건물 상세 id 4", path: buildingPath(4) },
	{ name: "데이터 출처", path: "/policies/data-sources" },
	{ name: "404", path: "/nope" },
];

for (const [label, viewport] of [
	["모바일", MOBILE],
	["데스크톱", DESKTOP],
] as const) {
	test.describe(`${label} ${viewport.width}x${viewport.height} 판단 금지`, () => {
		test.use({ viewport, colorScheme: "light" });

		for (const { name, path } of PAGES) {
			test(`${caseId("PR", 1)} ${label} ${name}에 판단 문구(적정, 위험, 이내, 가능)가 없음`, async ({
				page,
				allowedIssues,
			}) => {
				allowedIssues.push(...NOT_FOUND_PAGE);
				await gotoAndSettle(page, path);
				const text = await page.locator("body").innerText();
				for (const word of JUDGMENT_WORDS) {
					expect(text, `"${word}"가 화면 글자에 없음`).not.toContain(word);
				}
			});
		}
	});
}
