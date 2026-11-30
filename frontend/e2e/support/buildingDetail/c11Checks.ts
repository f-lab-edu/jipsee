import type { Page } from "@playwright/test";
import { readStyle } from "../policy/readStyle";
import { C6_TOKENS } from "./c6Tokens";
import {
	C11_BASE,
	C11_HEADS,
	C11_NOTICE,
	C11_SUMMARY,
	C11_TOKENS,
	type C11Row,
} from "./c11Fixtures";
import { hexToRgb } from "./hexToRgb";
import type { T } from "./makeT";
import { readTextMetrics, rectOf } from "./measure";

type Layout = "mobile" | "desktop";

/** 주변 전월세 거래 영역의 건수 줄, 목록, 확정일자 안내를 역할과 글자로 찾음 */
export function c11Parts(page: Page, layout: Layout) {
	const section = page.getByRole("region", { name: "주변 전월세 거래" });
	const notes = section.getByRole("note");
	return {
		section,
		summary: section.getByText(/^조건에 맞는 거래 .*건을 찾았어요/),
		count: section.getByText(/^\d+건$/),
		base: section.getByText(C11_BASE, { exact: true }),
		area: section.getByText("이 건물 거래 면적 ±10㎡로 고정돼요", {
			exact: true,
		}),
		confirmed: notes.filter({ hasText: "확정일자" }),
		table: section.getByRole("table", { name: "주변 전월세 거래" }),
		headers: section.getByRole("columnheader"),
		rows:
			layout === "mobile"
				? section.getByRole("listitem")
				: section.getByRole("row").filter({ has: page.getByRole("cell") }),
	};
}

/** 안쪽 왼쪽 끝과 오른쪽 끝: 모바일은 섹션 padding 16, 데스크톱은 카드 border 1과 padding 32 */
async function bounds(page: Page, layout: Layout) {
	const section = await rectOf(c11Parts(page, layout).section);
	const inset = layout === "mobile" ? 16 : 33;
	return { section, l: section.x + inset, r: section.r - inset };
}

/** 건수 줄: 문구, 굵은 건수, 기준 월, 글자 크기, 색, 양끝 정렬, 기준선 정렬, 간격 */
export async function c11CheckSummary(
	t: T,
	layout: Layout,
	count: number,
	label: string,
) {
	const tk = C6_TOKENS[t.theme];
	const mob = layout === "mobile";
	const p = c11Parts(t.page, layout);
	const b = await bounds(t.page, layout);
	t.eq(`${label} 건수 줄이 하나`, await p.summary.count(), 1);
	const text = ((await p.summary.textContent()) ?? "")
		.replace(/\s+/g, " ")
		.trim();
	t.eq(`${label} 문구`, text, `${C11_SUMMARY} ${count}건을 찾았어요`);
	t.eq(
		`${label} 굵은 건수 문구`,
		((await p.count.textContent()) ?? "").trim(),
		`${count}건`,
	);
	t.eq(
		`${label} 기준 월 문구`,
		((await p.base.textContent()) ?? "").trim(),
		C11_BASE,
	);
	const summaryStyle = await readStyle(p.summary, [
		"font-size",
		"line-height",
		"font-weight",
		"color",
	]);
	const countStyle = await readStyle(p.count, [
		"font-size",
		"line-height",
		"font-weight",
		"color",
	]);
	const baseStyle = await readStyle(p.base, [
		"font-size",
		"line-height",
		"font-weight",
		"color",
	]);
	t.eq(
		`${label} 문구 글자 ${mob ? "15/22" : "16/24"} regular`,
		[
			summaryStyle["font-size"],
			summaryStyle["line-height"],
			summaryStyle["font-weight"],
		],
		mob ? ["15px", "22px", "400"] : ["16px", "24px", "400"],
	);
	t.eq(
		`${label} 건수 글자 ${mob ? "15/22" : "16/24"} bold`,
		[
			countStyle["font-size"],
			countStyle["line-height"],
			countStyle["font-weight"],
		],
		mob ? ["15px", "22px", "700"] : ["16px", "24px", "700"],
	);
	t.eq(
		`${label} 기준 월 글자 ${mob ? "12/16" : "13/18"} regular`,
		[
			baseStyle["font-size"],
			baseStyle["line-height"],
			baseStyle["font-weight"],
		],
		mob ? ["12px", "16px", "400"] : ["13px", "18px", "400"],
	);
	t.color(
		`${label} 문구 색 fg.neutral`,
		summaryStyle.color,
		hexToRgb(tk.fgNeutral),
	);
	t.color(
		`${label} 건수 색 fg.neutral`,
		countStyle.color,
		hexToRgb(tk.fgNeutral),
	);
	t.color(
		`${label} 기준 월 색 fg.neutralMuted`,
		baseStyle.color,
		hexToRgb(tk.fgMuted),
	);
	const countMetrics = await readTextMetrics(p.count);
	const baseMetrics = await readTextMetrics(p.base);
	t.near(
		`${label} 건수 기준선과 기준 월 기준선이 같음`,
		countMetrics.baseline,
		baseMetrics.baseline,
		0.5,
	);
	const summaryBox = await rectOf(p.summary);
	const baseBox = await rectOf(p.base);
	const areaBox = await rectOf(p.area);
	t.near(`${label} 문구 x가 안쪽 왼쪽 끝`, summaryBox.x, b.l, 1);
	t.near(`${label} 기준 월 오른쪽 끝이 안쪽 오른쪽 끝`, baseBox.r, b.r, 1);
	// 모바일 건수 줄은 위 padding 4가 있어 글자 상자 위에서 4 더 올라감. 데스크톱 필터 상자는 아래 padding 16이 있음
	t.near(
		`${label} 줄이 필터 바로 아래 ${mob ? 16 : 20}`,
		summaryBox.y - (mob ? 4 : 0) - (areaBox.b + (mob ? 0 : 16)),
		mob ? 16 : 20,
		1.5,
	);
}

/** 행 내용: 개수, 순서, 계약 월, 구분 칩, 면적, 금액, 데스크톱은 머리 행 문구와 cell 개수 */
export async function c11CheckRows(
	t: T,
	layout: Layout,
	rows: C11Row[],
	label: string,
) {
	const p = c11Parts(t.page, layout);
	t.eq(`${label} 행 개수`, await p.rows.count(), rows.length);
	if (layout === "desktop" && rows.length > 0) {
		t.eq(
			`${label} 머리 행 columnheader 문구`,
			(await p.headers.allTextContents()).map((text) => text.trim()),
			C11_HEADS,
		);
	}
	if (rows.length === 0) {
		t.eq(`${label} table 없음`, await p.table.count(), 0);
	}
	for (const [index, [month, chip, area, amount]] of rows.entries()) {
		const row = p.rows.nth(index);
		const prefix = `${label} ${index + 1}행`;
		for (const [what, value] of [
			["계약 월", month],
			["구분 칩", chip],
			["면적", area],
			["금액", amount],
		] as const) {
			t.eq(
				`${prefix} ${what}`,
				await row.getByText(value, { exact: true }).count(),
				1,
			);
		}
		if (layout === "desktop") {
			t.eq(`${prefix} cell 개수`, await row.getByRole("cell").count(), 5);
			const order: number[] = [];
			for (const value of [chip, month, area, amount]) {
				order.push((await rectOf(row.getByText(value, { exact: true }))).x);
			}
			t.ok(
				`${prefix} 열 순서가 구분, 계약, 면적, 금액`,
				order.every((x, i) => i === 0 || x > (order[i - 1] ?? 0)),
				order,
				"오름차순",
			);
		}
	}
}

/** 목록 구조: 데스크톱은 이름이 주변 전월세 거래인 table, 모바일은 목록 */
export async function c11CheckStructure(
	t: T,
	layout: Layout,
	rowCount: number,
	label: string,
) {
	const p = c11Parts(t.page, layout);
	t.eq(
		`${label} 보이는 table 개수`,
		await p.table.count(),
		layout === "desktop" ? 1 : 0,
	);
	t.eq(`${label} 행 개수`, await p.rows.count(), rowCount);
	t.eq(
		`${label} 머리 행`,
		await p.headers.count(),
		layout === "desktop" ? C11_HEADS.length : 0,
	);
}

/** 확정일자 안내 상자 */
export async function c11CheckNotice(t: T, layout: Layout, label: string) {
	const k = C11_TOKENS[t.theme];
	const mob = layout === "mobile";
	const p = c11Parts(t.page, layout);
	t.eq(`${label} 확정일자 안내 개수`, await p.confirmed.count(), 1);
	const note = p.confirmed;
	const text = note.getByText(C11_NOTICE, { exact: true });
	t.eq(`${label} 안내 문구`, await text.count(), 1);
	const noteBox = await rectOf(note);
	const textBox = await rectOf(text);
	const textStyle = await readStyle(text, [
		"font-size",
		"line-height",
		"font-weight",
		"color",
	]);
	const noteStyle = await readStyle(note, [
		"background-color",
		"border-top-left-radius",
		"padding-top",
		"padding-right",
		"padding-bottom",
		"padding-left",
	]);
	t.eq(
		`${label} 안내 글자 14/20 regular`,
		[
			textStyle["font-size"],
			textStyle["line-height"],
			textStyle["font-weight"],
		],
		["14px", "20px", "400"],
	);
	t.color(
		`${label} 안내 배경 bg.informativeWeak`,
		noteStyle["background-color"],
		hexToRgb(k.informativeWeak),
	);
	t.color(
		`${label} 안내 글자색 fg.informativeContrast`,
		textStyle.color,
		hexToRgb(k.informativeContrast),
	);
	t.eq(`${label} 안내 둥글기 12`, noteStyle["border-top-left-radius"], "12px");
	t.ok(`${label} 안내 높이 50 이상`, noteBox.h >= 49.5, noteBox.h, "≥ 50");
	const icon = note.locator("svg");
	const iconBox = await rectOf(icon);
	t.eq(
		`${label} 아이콘 aria-hidden`,
		await icon.getAttribute("aria-hidden"),
		"true",
	);
	t.color(
		`${label} 안내 아이콘색 fg.informativeContrast`,
		(await readStyle(icon, ["color"])).color,
		hexToRgb(k.informativeContrast),
	);
	const section = await rectOf(p.section);
	if (mob) {
		t.eq(
			`${label} 안내 padding 14/16`,
			[
				noteStyle["padding-top"],
				noteStyle["padding-right"],
				noteStyle["padding-bottom"],
				noteStyle["padding-left"],
			],
			["14px", "16px", "14px", "16px"],
		);
		t.near(`${label} 아이콘 크기 18`, iconBox.w, 18, 0.5);
		t.near(
			`${label} 아이콘 y(상자 위 + 14 + 1)`,
			iconBox.y,
			noteBox.y + 15,
			0.5,
		);
		t.near(`${label} 아이콘 x(상자 x + 16)`, iconBox.x, noteBox.x + 16, 0.5);
		t.near(
			`${label} 문구 x(상자 x + 16 + 18 + 10)`,
			textBox.x,
			noteBox.x + 44,
			1,
		);
		t.near(`${label} 상자 x`, noteBox.x, section.x + 16, 0.5);
		t.near(`${label} 상자 w`, noteBox.w, section.w - 32, 0.5);
		t.near(`${label} 섹션 아래 padding 24`, section.b - noteBox.b, 24, 0.5);
	} else {
		t.eq(
			`${label} 안내 padding 14/18`,
			[
				noteStyle["padding-top"],
				noteStyle["padding-right"],
				noteStyle["padding-bottom"],
				noteStyle["padding-left"],
			],
			["14px", "18px", "14px", "18px"],
		);
		t.near(`${label} 아이콘 크기 20`, iconBox.w, 20, 0.5);
		t.near(
			`${label} 아이콘 세로 가운데`,
			iconBox.y + 10,
			noteBox.y + noteBox.h / 2,
			1,
		);
		t.near(`${label} 아이콘 x(상자 x + 18)`, iconBox.x, noteBox.x + 18, 0.5);
		t.near(
			`${label} 문구 x(상자 x + 18 + 20 + 10)`,
			textBox.x,
			noteBox.x + 48,
			1,
		);
		t.near(
			`${label} 문구 세로 가운데`,
			textBox.y + textBox.h / 2,
			noteBox.y + noteBox.h / 2,
			1.5,
		);
		t.near(`${label} 안내 높이 50(한 줄)`, noteBox.h, 50, 0.5);
		t.near(
			`${label} 상자 x(카드 x + border 1 + padding 32)`,
			noteBox.x,
			section.x + 33,
			0.5,
		);
		t.near(`${label} 상자 w`, noteBox.w, section.w - 66, 0.5);
		t.near(
			`${label} 섹션 아래(padding 28 + border 1)`,
			section.b - noteBox.b,
			29,
			0.5,
		);
	}
}
