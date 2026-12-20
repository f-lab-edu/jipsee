// S2 건물 상세 C11: 주변 전월세 거래 건수 줄, 목록, 행 링크, 구분 칩
// 기대값 출처: 설계 2절(상태표, 글자 크기, 주요 간격 건수 줄과 안내 상자와 주변 거래 목록), 3절(문구), 7절(색), 9절(role), 12절 18번(건물명 기호는 실제 이름으로 바꿔 건물명 문구는 검사하지 않음)과 31번(월세 금액),
//   캔버스 S2(Mobile|Desktop)(Default|Few|Zero)와 Dark* 보드의 NJ, NM, NF 데이터
// 2026-11-21 id 4의 위치 정보 없음 상태를 지워 C11-03, 04를 삭제함. 번호는 비워 둠. id 4는 id 2와 같은 0건 상태라 상태 표에 넣음
// 조건 확장 안내는 C12에서 보고, 질문하기(커밋 13)는 이후 커밋이라 여기서 보지 않음. 그래서 "조건에 맞는 거래 N건" 굵은 건수가 있는 줄만 건수 줄로 봄. 확정일자 안내와 면적 고정 문구는 없어야 함

import {
	c11CheckNoNotice,
	c11CheckRows,
	c11CheckStructure,
	c11CheckSummary,
	c11Parts,
} from "../support/buildingDetail/c11Checks";
import {
	C11_J,
	C11_LONG_NAMES,
	C11_STATES,
	C11_W,
} from "../support/buildingDetail/c11Fixtures";
import { readTextMetrics, rectOf } from "../support/buildingDetail/measure";
import type { Theme } from "../support/buildingDetail/tokens";
import { buildingPath } from "../support/buildingId";
import { caseId } from "../support/caseId";
import { readStyle } from "../support/policy/readStyle";
import { test } from "../support/test";
import { DESKTOP, MOBILE, MOBILE_COLUMN } from "../support/viewports";
import { waitForFrames } from "../support/waitForFrames";

const THEMES: Theme[] = ["light", "dark"];
const LAYOUTS = [
	["모바일", MOBILE, "mobile"],
	["데스크톱", DESKTOP, "desktop"],
] as const;
const WOLSE_AMOUNT = /^보증금 [\d,]+만원 \/ 월 \d+만원$/;

// 상태별 내용
for (const [layoutIndex, [name, viewport, layout]] of LAYOUTS.entries()) {
	test.describe(`${viewport.width}x${viewport.height} light`, () => {
		test.use({ viewport, colorScheme: "light" });

		test(`${caseId("C11", 1 + layoutIndex)} ${name} id 1, 2, 4, 5의 전세와 월세에서 건수, 기준 월, 행 순서와 내용, 행 링크, 구분 칩 색이 설계와 같고 확정일자 안내가 없음`, async ({
			t,
		}) => {
			for (const s of C11_STATES) {
				t.issues.length = 0;
				const status = await t.goto(`${buildingPath(s.id)}${s.q}`);
				const l = `${name} ${s.label}`;
				t.eq(`${l} 상태 코드`, status, 200);
				await c11CheckSummary(t, layout, s.count, l);
				await c11CheckRows(t, layout, s.rows, l);
				await c11CheckNoNotice(t, layout, l);
				for (const i of t.issues) t.fail(`${l}: ${i}`);
			}
		});
	});
}
// 모양과 위치: id 1 기본
for (const [themeIndex, theme] of THEMES.entries()) {
	test.describe(`${MOBILE.width}x${MOBILE.height} ${theme}`, () => {
		test.use({ viewport: MOBILE, colorScheme: theme });

		test(`${caseId("C11", 5 + 2 * themeIndex)} 모바일 ${theme} id 1은 건수 줄, 14개 목록 항목의 크기, 색, 간격이 설계와 같고 확정일자 안내가 없음`, async ({
			t,
		}) => {
			await t.goto(buildingPath(1));
			await c11CheckSummary(t, "mobile", 14, "모바일");
			await c11CheckRows(t, "mobile", C11_J, "모바일");
			await c11CheckNoNotice(t, "mobile", "모바일");
			const p = c11Parts(t.page, "mobile");
			t.near(
				"마지막 행 아래에서 섹션 아래까지 padding 24",
				(await rectOf(p.section)).b - (await rectOf(p.rows.last())).b,
				24,
				0.5,
			);
		});
	});
	test.describe(`${DESKTOP.width}x${DESKTOP.height} ${theme}`, () => {
		test.use({ viewport: DESKTOP, colorScheme: theme });

		test(`${caseId("C11", 6 + 2 * themeIndex)} 데스크톱 ${theme} id 1은 건수 줄, table 머리와 14개 행의 크기, 색, 열 너비, 간격이 설계와 같고 확정일자 안내가 없음`, async ({
			t,
		}) => {
			await t.goto(buildingPath(1));
			await c11CheckSummary(t, "desktop", 14, "데스크톱");
			await c11CheckRows(t, "desktop", C11_J, "데스크톱");
			await c11CheckNoNotice(t, "desktop", "데스크톱");
			const p = c11Parts(t.page, "desktop");
			t.near(
				"마지막 행 아래에서 섹션 아래까지(padding 28 + border 1)",
				(await rectOf(p.section)).b - (await rectOf(p.rows.last())).b,
				29,
				0.5,
			);
		});
	});
}

// 월세: 금액 표기와 폭
for (const [index, [name, viewport, layout]] of LAYOUTS.entries()) {
	test.describe(`${viewport.width}x${viewport.height} light`, () => {
		test.use({ viewport, colorScheme: "light" });

		test(`${caseId("C11", 9 + index)} ${name} 월세는 9개 항목의 금액이 보증금 / 월 형식이고 ${layout === "desktop" ? "한 줄에 들어감" : "최대 두 줄임"}`, async ({
			t,
		}) => {
			await t.goto(`${buildingPath(1)}?type=wolse`);
			await c11CheckSummary(t, layout, 9, `${name} 월세`);
			await c11CheckRows(t, layout, C11_W, `${name} 월세`);
			await c11CheckNoNotice(t, layout, `${name} 월세`);
			const p = c11Parts(t.page, layout);
			for (const [i, [, , , amount]] of C11_W.entries()) {
				t.ok(
					`${i + 1}행 금액이 "보증금 ... / 월 ..." 모양`,
					WOLSE_AMOUNT.test(amount),
					amount,
					"보증금 N만원 / 월 N만원",
				);
				const box = await rectOf(
					p.rows.nth(i).getByText(amount, { exact: true }),
				);
				const maxHeight = layout === "desktop" ? 24 : 48;
				t.ok(
					`${i + 1}행 금액이 ${layout === "desktop" ? "한 줄" : "최대 두 줄"}`,
					box.h <= maxHeight,
					box.h,
					`≤ ${maxHeight}`,
				);
			}
		});
	});
}
test.describe(`${MOBILE.width}x${MOBILE.height} dark`, () => {
	test.use({ viewport: MOBILE, colorScheme: "dark" });

	test("C11-11 모바일 다크 월세에서도 건수 줄 색이 다크 토큰과 같고 확정일자 안내가 없음", async ({
		t,
	}) => {
		await t.goto(`${buildingPath(1)}?type=wolse`);
		await c11CheckSummary(t, "mobile", 9, "다크 월세");
		await c11CheckNoNotice(t, "mobile", "다크 월세");
	});
});

// 0건(id 2): 건수 줄과 조건 확장 안내만
for (const [index, [name, viewport, layout, theme]] of (
	[
		["모바일", MOBILE, "mobile", "light"],
		["데스크톱", DESKTOP, "desktop", "dark"],
		["모바일", MOBILE, "mobile", "dark"],
		["데스크톱", DESKTOP, "desktop", "light"],
	] as const
).entries()) {
	test.describe(`${viewport.width}x${viewport.height} ${theme}`, () => {
		test.use({ viewport, colorScheme: theme });

		test(`${caseId("C11", 14 + index)} ${name} ${theme} id 2는 0건 건수 줄과 조건 확장 안내만 있고 목록과 확정일자 안내는 없음`, async ({
			t,
		}) => {
			for (const q of ["", "?type=wolse"]) {
				await t.goto(`${buildingPath(2)}${q}`);
				const l = `${name} id 2 ${q ? "월세" : "전세"}`;
				const p = c11Parts(t.page, layout);
				await c11CheckSummary(t, layout, 0, l);
				await c11CheckRows(t, layout, [], l);
				t.eq(
					`${l} 머리 행과 행 없음`,
					[await p.headers.count(), await p.rows.count()],
					[0, 0],
				);
				await c11CheckNoNotice(t, layout, l);
				t.near(
					`${l} 건수 줄 아래에서 섹션 아래까지(조건 확장 안내 70 + 간격 ${layout === "mobile" ? 16 : 20} + 섹션 아래 ${layout === "mobile" ? 24 : 29})`,
					(await rectOf(p.section)).b - (await rectOf(p.summary)).b,
					layout === "mobile" ? 16 + 70 + 24 : 20 + 70 + 29,
					1.5,
				);
			}
		});
	});
}

// 구조(role)
test.describe(`${DESKTOP.width}x${DESKTOP.height} light`, () => {
	test.use({ viewport: DESKTOP, colorScheme: "light" });

	test("C11-18 데스크톱 목록은 이름이 주변 전월세 거래인 table이고 머리 행과 14개 행, 행마다 cell 5개임", async ({
		t,
	}) => {
		await t.goto(buildingPath(1));
		await c11CheckStructure(t, "desktop", 14, "데스크톱");
		await c11CheckRows(t, "desktop", C11_J, "데스크톱");
	});
});
test.describe(`${MOBILE.width}x${MOBILE.height} light`, () => {
	test.use({ viewport: MOBILE, colorScheme: "light" });

	test("C11-19 모바일 목록은 목록 항목 14개이고 table과 머리 행이 보이지 않음", async ({
		t,
	}) => {
		await t.goto(buildingPath(1));
		await c11CheckStructure(t, "mobile", 14, "모바일");
	});
});

// 기준선 정렬
for (const [layoutIndex, [name, viewport, layout]] of LAYOUTS.entries()) {
	test.describe(`${viewport.width}x${viewport.height} light`, () => {
		test.use({ viewport, colorScheme: "light" });

		test(`${caseId("C11", 20 + layoutIndex)} ${name} 건수와 기준 월의 기준선이 같음(id 1, 2)`, async ({
			t,
		}) => {
			for (const id of [1, 2]) {
				await t.goto(buildingPath(id));
				const p = c11Parts(t.page, layout);
				const count = await readTextMetrics(p.count);
				const base = await readTextMetrics(p.base);
				t.near(
					`${name} id ${id} 기준선 차이`,
					count.baseline - base.baseline,
					0,
					0.5,
				);
			}
		});
	});
}

// 반응형
test.describe("320x700 light", () => {
	test.use({ viewport: { width: 320, height: 700 }, colorScheme: "light" });

	test("C11-22 320px에서 id 1 전세와 월세, id 2는 가로 스크롤이 없고 목록 금액이 행 안쪽에 들어옴", async ({
		t,
	}) => {
		for (const [id, q] of [
			[1, ""],
			[1, "?type=wolse"],
			[2, ""],
		] as const) {
			await t.goto(`${buildingPath(id)}${q}`);
			const m = await t.measure();
			const l = `id ${id}${q ? " 월세" : ""}`;
			const p = c11Parts(t.page, "mobile");
			t.ok(
				`${l} 가로 스크롤`,
				m.scrollW <= m.vw,
				m.scrollW,
				`문서 폭 ≤ ${m.vw}`,
			);
			const section = await rectOf(p.section);
			t.near(`${l} 섹션 w`, section.w, 320 - 2 * MOBILE_COLUMN.x, 0.5);
			const left = section.x + 16;
			const right = section.r - 16;
			const rowsByState: Record<string, typeof C11_J> = {
				"1": C11_J,
				"1?type=wolse": C11_W,
			};
			const rows = rowsByState[`${id}${q}`] ?? [];
			for (const [i, [, , , amount]] of rows.entries()) {
				const row = p.rows.nth(i);
				const amountBox = await rectOf(row.getByText(amount, { exact: true }));
				const rowBox = await rectOf(row);
				const nameBox = await rectOf(row.locator("p, span").first());
				t.near(`${l} ${i + 1}행 오른쪽 끝`, rowBox.r, right, 0.5);
				t.ok(
					`${l} ${i + 1}행 금액이 행 안에서 폭 45% 이하`,
					amountBox.w <= (right - left) * 0.45 + 0.5,
					amountBox.w,
					`≤ ${(right - left) * 0.45}`,
				);
				t.ok(
					`${l} ${i + 1}행 금액 오른쪽 끝이 행 오른쪽 끝`,
					Math.abs(amountBox.r - right) <= 0.5,
					amountBox.r,
					String(right),
				);
				t.ok(
					`${l} ${i + 1}행 첫 글자 줄이 금액과 겹치지 않음`,
					nameBox.r <= amountBox.x + 0.5 ||
						nameBox.y + nameBox.h <= amountBox.y + 0.5,
					[nameBox.r, amountBox.x],
					"겹치지 않음",
				);
			}
			t.eq(`${l} 확정일자 안내 개수`, await p.confirmed.count(), 0);
		}
	});
});
test.describe("768x900 light", () => {
	test.use({ viewport: { width: 768, height: 900 }, colorScheme: "light" });

	test("C11-23 768px 태블릿에서 모바일 구조의 목록이 폭 720 열 안에서 같은 행 모양으로 나옴", async ({
		t,
	}) => {
		await t.goto(buildingPath(1));
		const p = c11Parts(t.page, "mobile");
		// 카드가 없어 열 폭 720을 그대로 씀(2026-11-13 흰 세로 열)
		t.near("섹션 w(열 720)", (await rectOf(p.section)).w, 720, 1);
		await c11CheckSummary(t, "mobile", 14, "태블릿");
		await c11CheckRows(t, "mobile", C11_J, "태블릿");
		await c11CheckNoNotice(t, "mobile", "태블릿");
	});
});
test.describe("1279x900 light", () => {
	test.use({ viewport: { width: 1279, height: 900 }, colorScheme: "light" });

	test("C11-24 1279px와 1280px 사이에서 목록이 항목 14개에서 table(머리 + 14개 행)로 한 번에 바뀌고 하나만 보임", async ({
		t,
	}) => {
		await t.goto(buildingPath(1));
		const step = async (label: string, w: number, desktop: boolean) => {
			await t.page.setViewportSize({ width: w, height: 900 });
			await waitForFrames(t.page);
			const layout = desktop ? "desktop" : "mobile";
			const p = c11Parts(t.page, layout);
			await c11CheckStructure(t, layout, 14, label);
			t.eq(`${label} 건수 줄 개수`, await p.summary.count(), 1);
			t.eq(`${label} 확정일자 안내 개수`, await p.confirmed.count(), 0);
			t.eq(
				`${label} 건수 줄 기준 월 글자 크기`,
				(await readStyle(p.base, ["font-size"]))["font-size"],
				desktop ? "13px" : "12px",
			);
		};
		await step("1279", 1279, false);
		await step("1280", 1280, true);
		await step("다시 1279", 1279, false);
	});
});

// 중복 id와 오류
test.describe(`${MOBILE.width}x${MOBILE.height} light`, () => {
	test.use({ viewport: MOBILE, colorScheme: "light" });

	test("C11-25 모든 건물과 필터에서 id가 중복되지 않고 콘솔 오류와 hydration 경고가 없음", async ({
		t,
	}) => {
		for (const [id, q] of [
			[1, ""],
			[1, "?type=wolse"],
			[2, ""],
			[4, ""],
			[5, ""],
		] as const) {
			t.issues.length = 0;
			await t.goto(`${buildingPath(id)}${q}`);
			const m = await t.measure();
			t.eq(`id ${id}${q ? " 월세" : ""} 중복 id`, m.dupIds, []);
			for (const i of t.issues) t.fail(`id ${id}${q ? " 월세" : ""}: ${i}`);
		}
	});
});

// 건물명 한 줄 말줄임 (설계 12절 32번, 사용자가 정함). 목업 데이터를 바꿀 수 없어 첫 행의 건물명 글자를 직접 바꿈
for (const [layoutIndex, [name, viewport, layout]] of LAYOUTS.entries()) {
	for (const [nameIndex, [label, longName]] of C11_LONG_NAMES.entries()) {
		test.describe(`${viewport.width}x${viewport.height} light`, () => {
			test.use({ viewport, colorScheme: "light" });

			test(`${caseId("C11", 26 + layoutIndex * C11_LONG_NAMES.length + nameIndex)} ${name} 목록의 건물명이 ${label}이면 한 줄로 말줄임되고 옆 칸과 페이지 폭을 넘지 않음`, async ({
				t,
			}) => {
				await t.goto(buildingPath(1));
				const p = c11Parts(t.page, layout);
				const row = p.rows.first();
				const original = ((await row.innerText()).split("\n")[0] ?? "").trim();
				const nameEl = row.getByText(original, { exact: true }).first();
				await nameEl.evaluate((element, text) => {
					element.textContent = text;
				}, longName);
				await waitForFrames(t.page);
				const edited = row.getByText(longName, { exact: true }).first();
				const box = await rectOf(edited);
				const style = await readStyle(edited, [
					"line-height",
					"text-overflow",
					"overflow-x",
				]);
				const clipped = await edited.evaluate(
					(element) => element.scrollWidth > element.clientWidth,
				);
				t.eq("줄 높이", style["line-height"], "22px");
				t.near("건물명 높이가 한 줄(22)", box.h, 22, 0.5);
				t.ok(
					"글자가 잘림(scrollWidth > clientWidth)",
					clipped,
					clipped,
					"true",
				);
				t.eq("text-overflow", style["text-overflow"], "ellipsis");
				t.eq("overflow-x", style["overflow-x"], "hidden");
				const rowBox = await rectOf(row);
				t.ok(
					"건물명 오른쪽이 행 안",
					box.r <= rowBox.r + 0.5,
					[box.r, rowBox.r],
					"name.right <= row.right",
				);
				const chipOrAmount = row
					.getByText(layout === "mobile" ? /만원$|억$/ : /^(신규|갱신)$/)
					.first();
				const neighbor = await rectOf(chipOrAmount);
				t.ok(
					layout === "mobile"
						? "건물명이 금액을 침범하지 않음"
						: "건물명이 구분 칸을 침범하지 않음",
					box.r <= neighbor.x + 0.5,
					[box.r, neighbor.x],
					"name.right <= neighbor.left",
				);
				const m = await t.measure();
				t.ok("가로 스크롤이 없음", m.scrollW <= m.vw, m.scrollW, `≤ ${m.vw}`);
			});
		});
	}
}
