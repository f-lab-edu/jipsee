// S2 건물 상세 C10: 주변 전월세 거래 골격과 필터
// 2026-11-09 피드백 9번: 필터 칩을 Seed Select 선택 상자로 바꿈. 선택 상자 문구, 선택지 목록, 선택 후 주소로 확인함
// 기대값 출처: 설계 2절(상태표, 주요 간격 주변 필터와 면적 고정 줄과 안내 상자), 3절(문구), 7절(색), 9절(role), 4.3절과 계획 커밋 10(쿼리 처리), 캔버스 S2(Mobile|Desktop)(Default|Few)와 Dark* 보드
// 2026-11-21 반경과 위치 정보 없음 상태를 지움(지오코딩 폐기, 같은 법정동 조회). C10-11부터 15는 위치 정보 없음 TC라 삭제함. 번호는 비워 둠. 반경 쿼리는 모르는 쿼리로 무시함
// 건수 줄, 목록, 조건 확장 안내, 확정일자 안내, 질문하기는 이후 커밋이라 여기서 보지 않음

import {
	c10CheckFilterContent,
	c10CheckFilterLayout,
	c10CheckOptions,
	c10CheckShell,
	c10CheckTriggers,
	c10Parts,
} from "../support/buildingDetail/c10Checks";
import {
	C10_DEFAULT,
	C10_FILTER_IDS,
	C10_QUERY_CASES,
	type C10Cond,
} from "../support/buildingDetail/c10Fixtures";
import { c10NearbyHref } from "../support/buildingDetail/c10NearbyHref";
import { rectOf } from "../support/buildingDetail/measure";
import type { Theme } from "../support/buildingDetail/tokens";
import { buildingPath } from "../support/buildingId";
import { caseId } from "../support/caseId";
import { test } from "../support/test";
import { DESKTOP, MOBILE } from "../support/viewports";
import { waitForAnimations } from "../support/waitForAnimations";
import { waitForFrames } from "../support/waitForFrames";
import { waitForPageReady } from "../support/waitForPageReady";

const THEMES: Theme[] = ["light", "dark"];
const LAYOUTS = [
	["모바일", MOBILE, "mobile"],
	["데스크톱", DESKTOP, "desktop"],
] as const;

// 모바일 id 1 기본
for (const [themeIndex, theme] of THEMES.entries()) {
	test.describe(`${MOBILE.width}x${MOBILE.height} ${theme}`, () => {
		test.use({ viewport: MOBILE, colorScheme: theme });

		test(`${caseId("C10", 1 + themeIndex)} 모바일 ${theme} id 1은 주변 전월세 거래 섹션 껍데기, 선택 상자 문구와 모양, 선택지 목록, 면적 고정 줄이 설계와 같음`, async ({
			t,
		}) => {
			await t.goto(buildingPath(1));
			await c10CheckShell(t, "mobile", "모바일");
			await c10CheckFilterContent(t, C10_DEFAULT, "모바일");
			await c10CheckTriggers(t, "mobile", "모바일");
			await c10CheckFilterLayout(t, "mobile", "모바일");
			await c10CheckOptions(t, C10_DEFAULT, "모바일");
		});
	});
}
test.describe(`${MOBILE.width}x${MOBILE.height} light`, () => {
	test.use({ viewport: MOBILE, colorScheme: "light" });

	test("C10-03 모바일 id 1에 ?type=wolse가 붙으면 유형 선택 상자가 월세를 보여 주고 선택지 목록에서 월세만 선택됨", async ({
		t,
	}) => {
		await t.goto(`${buildingPath(1)}?type=wolse`);
		const cond = { ...C10_DEFAULT, type: "wolse" };
		await c10CheckFilterContent(t, cond, "월세");
		await c10CheckOptions(t, cond, "월세");
	});
});
test.describe(`${MOBILE.width}x${MOBILE.height} dark`, () => {
	test.use({ viewport: MOBILE, colorScheme: "dark" });

	test("C10-04 모바일 다크 id 1에 ?type=wolse가 붙어도 선택 상자가 월세를 보여 주고 선택지 목록이 열림", async ({
		t,
	}) => {
		await t.goto(`${buildingPath(1)}?type=wolse`);
		const cond = { ...C10_DEFAULT, type: "wolse" };
		await c10CheckFilterContent(t, cond, "월세");
		await c10CheckOptions(t, cond, "월세");
	});
});

// 데스크톱 id 1 기본
for (const [themeIndex, theme] of THEMES.entries()) {
	test.describe(`${DESKTOP.width}x${DESKTOP.height} ${theme}`, () => {
		test.use({ viewport: DESKTOP, colorScheme: theme });

		test(`${caseId("C10", 5 + themeIndex)} 데스크톱 ${theme} id 1은 주변 전월세 거래 카드, 필터 배치(간격 12/28), 선택 상자, 선택지 목록, 면적 고정 줄이 설계와 같음`, async ({
			t,
		}) => {
			await t.goto(buildingPath(1));
			await c10CheckShell(t, "desktop", "데스크톱");
			await c10CheckFilterContent(t, C10_DEFAULT, "데스크톱");
			await c10CheckTriggers(t, "desktop", "데스크톱");
			await c10CheckFilterLayout(t, "desktop", "데스크톱");
			await c10CheckOptions(t, C10_DEFAULT, "데스크톱");
		});
	});
}
test.describe(`${DESKTOP.width}x${DESKTOP.height} light`, () => {
	test.use({ viewport: DESKTOP, colorScheme: "light" });

	test("C10-07 데스크톱 id 1에 ?type=wolse가 붙으면 유형 선택 상자가 월세를 보여 주고 선택지 목록에서 월세만 선택됨", async ({
		t,
	}) => {
		await t.goto(`${buildingPath(1)}?type=wolse`);
		const cond = { ...C10_DEFAULT, type: "wolse" };
		await c10CheckFilterContent(t, cond, "월세");
		await c10CheckOptions(t, cond, "월세");
	});
});
test.describe(`${DESKTOP.width}x${DESKTOP.height} dark`, () => {
	test.use({ viewport: DESKTOP, colorScheme: "dark" });

	test("C10-08 데스크톱 다크 id 1에 ?type=wolse가 붙어도 선택 상자가 월세를 보여 주고 선택지 목록이 열림", async ({
		t,
	}) => {
		await t.goto(`${buildingPath(1)}?type=wolse`);
		const cond = { ...C10_DEFAULT, type: "wolse" };
		await c10CheckFilterContent(t, cond, "월세");
		await c10CheckOptions(t, cond, "월세");
	});
});

// 면적 고정 줄
for (const [layoutIndex, [name, viewport, layout]] of LAYOUTS.entries()) {
	test.describe(`${viewport.width}x${viewport.height} light`, () => {
		test.use({ viewport, colorScheme: "light" });

		test(`${caseId("C10", 9 + layoutIndex)} ${name} 면적 고정 줄이 모든 건물에 있음`, async ({
			t,
		}) => {
			for (const id of C10_FILTER_IDS) {
				await t.goto(buildingPath(id));
				await c10CheckFilterContent(t, C10_DEFAULT, `id ${id}`);
				await c10CheckFilterLayout(t, layout, `id ${id}`);
			}
		});
	});
}

// 중복 id, 레이아웃
for (const [layoutIndex, [name, viewport]] of LAYOUTS.entries()) {
	test.describe(`${viewport.width}x${viewport.height} light`, () => {
		test.use({ viewport, colorScheme: "light" });

		test(`${caseId("C10", 16 + layoutIndex)} ${name}에서 주변 거래 영역과 제목이 하나만 보이고 선택 상자 두 개가 각자 이름을 가지며 문서에 같은 id가 없음`, async ({
			t,
		}) => {
			for (const id of [1, 4]) {
				await t.goto(buildingPath(id));
				const p = c10Parts(t.page);
				t.eq(`id ${id} 문서 안 중복 id`, (await t.measure()).dupIds, []);
				t.eq(`id ${id} 보이는 영역 개수`, await p.section.count(), 1);
				t.eq(`id ${id} 보이는 제목 개수`, await p.title.count(), 1);
				t.eq(
					`id ${id} 이름이 있는 선택 상자 개수`,
					await p.section.getByRole("combobox").count(),
					2,
				);
			}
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

		test(`${caseId("C10", 18 + index)} ${w}px에서 주변 거래가 ${mobile ? "모바일(섹션 x 0, 폭 가득)" : "데스크톱(카드 폭 748)"} 하나만 보임`, async ({
			t,
		}) => {
			await t.goto(buildingPath(1));
			const p = c10Parts(t.page);
			t.eq("보이는 제목 개수", await p.title.count(), 1);
			t.eq(
				"보이는 선택 상자 개수",
				await p.section.getByRole("combobox").count(),
				2,
			);
			const section = await rectOf(p.section);
			if (mobile) {
				t.near("섹션 w가 열 폭 720과 같음", section.w, 720, 1);
			} else {
				t.near("카드 w", section.w, 748, 1);
			}
			const m = await t.measure();
			t.ok(
				"가로 스크롤 없음",
				m.scrollW <= m.vw,
				m.scrollW,
				`문서 폭 ≤ ${m.vw}`,
			);
			t.eq("면적 줄 개수", await p.area.count(), 1);
		});
	});
}
test.describe("1280x900 light", () => {
	test.use({ viewport: { width: 1280, height: 900 }, colorScheme: "light" });

	test("C10-20 1280px에서 id 1, 4의 주변 거래가 가로 스크롤 없이 들어옴", async ({
		t,
	}) => {
		for (const id of [1, 4]) {
			await t.goto(buildingPath(id));
			const m = await t.measure();
			t.ok(
				`id ${id} 가로 스크롤 없음`,
				m.scrollW <= m.vw,
				m.scrollW,
				`≤ ${m.vw}`,
			);
		}
	});
});
test.describe("320x700 light", () => {
	test.use({ viewport: { width: 320, height: 700 }, colorScheme: "light" });

	test("C10-21 320px에서 id 1, 4의 주변 거래가 가로 스크롤 없이 들어오고 선택 상자가 모두 화면 안에 있음", async ({
		t,
	}) => {
		for (const id of [1, 4]) {
			await t.goto(buildingPath(id));
			const m = await t.measure();
			const p = c10Parts(t.page);
			t.ok(
				`id ${id} 가로 스크롤 없음`,
				m.scrollW <= m.vw,
				m.scrollW,
				`문서 폭 ≤ ${m.vw}`,
			);
			for (const name of ["period", "type"] as const) {
				const trigger = await rectOf(p.trigger(name));
				t.ok(
					`id ${id} ${name} 선택 상자 오른쪽 끝이 화면 안`,
					trigger.r <= m.vw - 16 + 0.5,
					trigger.r,
					`≤ ${m.vw - 16}`,
				);
			}
			const area = await rectOf(p.area);
			t.ok(
				`id ${id} 면적 문구 오른쪽 끝이 화면 안`,
				area.r <= m.vw - 16 + 0.5,
				area.r,
				`≤ ${m.vw - 16}`,
			);
		}
	});
});

// 쿼리 처리(Review Focus 2): 항목 하나가 잘못되어도 그 항목만 기본값이고 나머지는 유지
for (const [layoutIndex, [name, viewport]] of LAYOUTS.entries()) {
	test.describe(`${viewport.width}x${viewport.height} light`, () => {
		test.use({ viewport, colorScheme: "light" });

		test(`${caseId("C10", 22 + layoutIndex)} ${name} 쿼리가 잘못된 항목만 기본값(12, 전세)이 되고 나머지 조건은 유지되며 오류가 없음`, async ({
			t,
		}) => {
			for (const [label, q, change] of C10_QUERY_CASES) {
				const cond = { ...C10_DEFAULT, ...change };
				t.issues.length = 0;
				const status = await t.goto(`${buildingPath(1)}${q}`);
				t.eq(`${label} 상태 코드`, status, 200);
				await c10CheckFilterContent(t, cond, label);
				for (const i of t.issues) t.fail(`${label}: ${i}`);
			}
		});
	});
}

// 선택지 고르기: 쿼리 변경, 선택 상자 문구 변경, 스크롤 위치 유지
for (const [layoutIndex, [name, viewport]] of LAYOUTS.entries()) {
	test.describe(`${viewport.width}x${viewport.height} light`, () => {
		test.use({ viewport, colorScheme: "light" });

		test(`${caseId("C10", 24 + layoutIndex)} ${name}에서 선택지를 고르면 쿼리와 선택 상자 문구가 바뀌고 다른 조건은 유지되며 스크롤 위치가 유지됨`, async ({
			t,
		}) => {
			await t.goto(buildingPath(1));
			let cond: C10Cond = { ...C10_DEFAULT };
			const steps: [keyof C10Cond, string, string, number | string][] = [
				["type", "유형", "월세", "wolse"],
				["period", "기간", "6개월", 6],
				["type", "유형", "전세", "jeonse"],
			];
			t.issues.length = 0;
			for (const [name2, group, text, value] of steps) {
				const trigger = t.page.getByRole("combobox", { name: group });
				await trigger.scrollIntoViewIfNeeded();
				await waitForFrames(t.page);
				const before = await t.page.evaluate(() => window.scrollY);
				t.ok(
					`${text} 고르기 전 스크롤이 0보다 큼(스크롤 유지를 볼 수 있음)`,
					before > 0,
					before,
					"> 0",
				);
				cond = { ...cond, [name2]: value };
				const url = c10NearbyHref(1, cond);
				await trigger.click();
				// 선택지 목록이 자리를 잡기 전에 누르면 Playwright가 화면을 스크롤하므로 기다림
				await waitForAnimations(t.page);
				await t.page.getByRole("option", { name: text, exact: true }).click();
				await t.page
					.waitForURL((u) => u.pathname + u.search === url, { timeout: 15000 })
					.catch(() => undefined);
				await waitForFrames(t.page);
				const now = await t.page.evaluate(
					() => location.pathname + location.search,
				);
				t.eq(`${text} 고른 뒤 주소`, now, url);
				const after = await t.page.evaluate(() => window.scrollY);
				t.near(`${text} 고른 뒤 스크롤 위치 유지`, after, before, 2);
				await c10CheckFilterContent(t, cond, `${text} 선택 후`);
			}
			for (const i of t.issues) t.fail(i);
		});
	});
}
test.describe(`${MOBILE.width}x${MOBILE.height} light`, () => {
	test.use({ viewport: MOBILE, colorScheme: "light" });

	test("C10-26 선택지를 고르지 않고 직접 주소로 들어가도 선택 상자가 같은 값을 보여 줌(새로고침 시 유지)", async ({
		t,
	}) => {
		await t.goto(`${buildingPath(1)}?period=24&type=wolse`);
		await c10CheckFilterContent(t, { period: 24, type: "wolse" }, "직접 진입");
		await t.page.reload({ waitUntil: "load" });
		await waitForPageReady(t.page);
		await c10CheckFilterContent(t, { period: 24, type: "wolse" }, "새로고침");
	});
});
