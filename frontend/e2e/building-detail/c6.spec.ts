// S2 건물 상세 C6 거래 이력: 현재 건물 거래 목록
// 기대값 출처: 설계 2절(글자 크기, 주요 간격 거래 목록 행), 3절(거래 이력 문구), 7절(색), 9절(role), 12절 29번, 캔버스 보드 S2(Mobile|Desktop)(Default|NoLoc|Few)와 Dark* 보드
// 점 그래프와 주변 전월세 거래는 이후 커밋이라 여기서 보지 않음. 그래서 제목 아래 간격 같은 절대 위치는 검사하지 않고 목록 안의 상대 위치만 봄
// 배지 상자(배경, 둥글기, 안쪽 여백)는 접근성 트리에 없어 확인하지 않고 배지 글자만 확인함. 앱이 배지 상자에 testid를 주면 다시 넣음

import {
	c6CheckDealsBottom,
	c6CheckDesktopDeals,
	c6CheckDesktopSection,
	c6CheckMobileDeals,
	c6CheckMobileSection,
	c6Parts,
} from "../support/buildingDetail/c6Checks";
import { DEALS } from "../support/buildingDetail/c6Deals";
import { C6_TOKENS } from "../support/buildingDetail/c6Tokens";
import { rectOf } from "../support/buildingDetail/measure";
import { buildingPath } from "../support/buildingId";
import { caseId } from "../support/caseId";
import { test } from "../support/test";
import { DESKTOP, MOBILE, MOBILE_COLUMN } from "../support/viewports";

// ---- 모바일 ----
test.describe(`${MOBILE.width}x${MOBILE.height} light`, () => {
	test.use({ viewport: MOBILE, colorScheme: "light" });

	test(`${caseId("C6", 1)} 모바일 id 1은 거래 이력 섹션 제목과 7건의 목록 항목이 설계와 같음`, async ({
		t,
	}) => {
		await t.goto(buildingPath(1));
		const tk = C6_TOKENS.light;
		await c6CheckMobileSection(t, tk, MOBILE_COLUMN.x, MOBILE_COLUMN.width);
		t.eq("목록 항목 7개", await c6Parts(t.page, "mobile").rows.count(), 7);
		await c6CheckMobileDeals(
			t,
			DEALS[1],
			tk,
			MOBILE_COLUMN.x,
			MOBILE_COLUMN.width,
		);
		await c6CheckDealsBottom(t, "mobile", 24);
	});
	for (const [index, id] of [2, 4, 5].entries()) {
		test(`${caseId("C6", 2 + index)} 모바일 id ${id}의 거래 목록이 캔버스 보드와 같음 (${DEALS[id].length}건)`, async ({
			t,
		}) => {
			await t.goto(buildingPath(id));
			await c6CheckMobileDeals(
				t,
				DEALS[id],
				C6_TOKENS.light,
				MOBILE_COLUMN.x,
				MOBILE_COLUMN.width,
			);
			await c6CheckDealsBottom(t, "mobile", 24);
		});
	}
	test(`${caseId("C6", 5)} 모바일 id 1에 ?type=wolse가 붙어도 거래 이력 목록이 기본과 같음`, async ({
		t,
	}) => {
		await t.goto(`${buildingPath(1)}?type=wolse`);
		t.eq("목록 항목 7개", await c6Parts(t.page, "mobile").rows.count(), 7);
		await c6CheckMobileDeals(
			t,
			DEALS[1],
			C6_TOKENS.light,
			MOBILE_COLUMN.x,
			MOBILE_COLUMN.width,
		);
	});
});
test.describe(`${MOBILE.width}x${MOBILE.height} dark`, () => {
	test.use({ viewport: MOBILE, colorScheme: "dark" });

	test(`${caseId("C6", 6)} 모바일 다크에서 id 1의 거래 이력 색이 다크 토큰과 같음`, async ({
		t,
	}) => {
		await t.goto(buildingPath(1));
		const tk = C6_TOKENS.dark;
		await c6CheckMobileSection(t, tk, MOBILE_COLUMN.x, MOBILE_COLUMN.width);
		await c6CheckMobileDeals(
			t,
			DEALS[1],
			tk,
			MOBILE_COLUMN.x,
			MOBILE_COLUMN.width,
		);
	});
	test(`${caseId("C6", 7)} 모바일 다크에서 id 4의 거래 목록이 다크 토큰과 같음 (3건)`, async ({
		t,
	}) => {
		await t.goto(buildingPath(4));
		await c6CheckMobileDeals(
			t,
			DEALS[4],
			C6_TOKENS.dark,
			MOBILE_COLUMN.x,
			MOBILE_COLUMN.width,
		);
	});
});
test.describe("320x700 light", () => {
	test.use({ viewport: { width: 320, height: 700 }, colorScheme: "light" });

	test("C6-10 320px에서 거래 목록이 가로 스크롤 없이 들어오고 금액 칸이 행 폭의 55%를 넘지 않음", async ({
		t,
	}) => {
		for (const id of [1, 4]) {
			await t.goto(buildingPath(id));
			const m = await t.measure();
			t.ok(
				`id ${id} 가로 스크롤`,
				m.scrollW <= m.vw,
				m.scrollW,
				`문서 폭 ≤ ${m.vw}`,
			);
			await c6CheckMobileDeals(
				t,
				DEALS[id],
				C6_TOKENS.light,
				MOBILE_COLUMN.x,
				320 - 2 * MOBILE_COLUMN.x,
			);
		}
	});
});
test.describe("768x900 light", () => {
	test.use({ viewport: { width: 768, height: 900 }, colorScheme: "light" });

	test("C6-11 768px 태블릿에서 모바일 레이아웃의 거래 목록이 폭 720 열 안에서 같은 구조로 나옴", async ({
		t,
	}) => {
		await t.goto(buildingPath(1));
		const p = c6Parts(t.page, "mobile");
		// 카드가 없어 열 폭 720을 그대로 씀(2026-11-13 흰 세로 열)
		const section = await rectOf(p.section);
		t.near("섹션 w (열 720)", section.w, 720, 1);
		t.eq("table 없음", await p.table.count(), 0);
		t.eq("목록 항목 7개", await p.rows.count(), 7);
		await c6CheckMobileDeals(t, DEALS[1], C6_TOKENS.light, section.x, 720);
	});
});

// ---- 데스크톱 ----
test.describe(`${DESKTOP.width}x${DESKTOP.height} light`, () => {
	test.use({ viewport: DESKTOP, colorScheme: "light" });

	test("C6-12 데스크톱 id 1은 거래 이력 카드, 제목, table 머리와 7개 행이 설계와 같음", async ({
		t,
	}) => {
		await t.goto(buildingPath(1));
		const tk = C6_TOKENS.light;
		await c6CheckDesktopSection(t, tk);
		await c6CheckDesktopDeals(t, DEALS[1], tk, 144 + 1 + 32, 748 - 2 - 64);
		await c6CheckDealsBottom(t, "desktop", 28 + 1);
	});
	for (const [index, id] of [2, 4, 5].entries()) {
		test(`${caseId("C6", 13 + index)} 데스크톱 id ${id}의 거래 표가 캔버스 보드와 같음 (${DEALS[id].length}건)`, async ({
			t,
		}) => {
			await t.goto(buildingPath(id));
			await c6CheckDesktopDeals(t, DEALS[id], C6_TOKENS.light, 177, 682);
			await c6CheckDealsBottom(t, "desktop", 29);
		});
	}
	test("C6-16 데스크톱 id 1에 ?type=wolse가 붙어도 거래 표가 기본과 같음", async ({
		t,
	}) => {
		await t.goto(`${buildingPath(1)}?type=wolse`);
		await c6CheckDesktopDeals(t, DEALS[1], C6_TOKENS.light, 177, 682);
	});
});
test.describe(`${DESKTOP.width}x${DESKTOP.height} dark`, () => {
	test.use({ viewport: DESKTOP, colorScheme: "dark" });

	test("C6-17 데스크톱 다크에서 id 1의 거래 이력 색이 다크 토큰과 같음", async ({
		t,
	}) => {
		await t.goto(buildingPath(1));
		const tk = C6_TOKENS.dark;
		await c6CheckDesktopSection(t, tk);
		await c6CheckDesktopDeals(t, DEALS[1], tk, 177, 682);
	});
	test("C6-18 데스크톱 다크에서 id 4의 거래 표가 다크 토큰과 같음 (3건)", async ({
		t,
	}) => {
		await t.goto(buildingPath(4));
		await c6CheckDesktopDeals(t, DEALS[4], C6_TOKENS.dark, 177, 682);
	});
});

// ---- 공통: 영역 이름, 레이아웃 전환 ----
for (const [index, [name, viewport, layout]] of (
	[
		["모바일", MOBILE, "mobile"],
		["데스크톱", DESKTOP, "desktop"],
	] as const
).entries()) {
	test.describe(`${viewport.width}x${viewport.height} light`, () => {
		test.use({ viewport, colorScheme: "light" });

		test(`${caseId("C6", 21 + index)} ${name}에서 거래 이력 영역이 하나만 보이고 제목이 영역 이름이며 문서에 같은 id가 없음`, async ({
			t,
		}) => {
			await t.goto(buildingPath(1));
			const p = c6Parts(t.page, layout);
			t.eq("문서 안 중복 id", (await t.measure()).dupIds, []);
			t.eq("보이는 거래 이력 영역 개수", await p.section.count(), 1);
			t.eq(
				"제목 문구",
				((await p.title.textContent()) ?? "").trim(),
				"거래 이력",
			);
			t.eq(
				"제목이 영역 안에 있음",
				await p.section.getByRole("heading", { name: "거래 이력" }).count(),
				1,
			);
		});
	});
}
for (const [index, [w, mobile]] of (
	[
		[1279, true],
		[1280, false],
	] as const
).entries()) {
	test.describe(`${w}x900 light`, () => {
		test.use({ viewport: { width: w, height: 900 }, colorScheme: "light" });

		test(`${caseId("C6", 23 + index)} ${w}px에서 거래 이력이 ${mobile ? "모바일 목록" : "데스크톱 표(table)"} 하나만 보임`, async ({
			t,
		}) => {
			await t.goto(buildingPath(1));
			const p = c6Parts(t.page, mobile ? "mobile" : "desktop");
			t.eq("보이는 거래 이력 섹션 개수", await p.section.count(), 1);
			t.eq("보이는 table 개수", await p.table.count(), mobile ? 0 : 1);
			t.eq("행 수", await p.rows.count(), 7);
			const m = await t.measure();
			t.ok(
				"가로 스크롤 없음",
				m.scrollW <= m.vw,
				m.scrollW,
				`문서 폭 ≤ ${m.vw}`,
			);
		});
	});
}
