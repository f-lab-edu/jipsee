import type { Locator, Page } from "@playwright/test";
import { readStyle } from "../policy/readStyle";
import { MOBILE_COLUMN } from "../viewports";
import type { C6Tokens } from "./c6Tokens";
import { DEAL_COLUMNS } from "./dealColumns";
import type { DealExpectation } from "./dealExpectation";
import { hexToRgb } from "./hexToRgb";
import type { T } from "./makeT";
import { type Rect, rectOf } from "./measure";
import { seedBadgeStyle } from "./seedBadgeStyle";

type Layout = "mobile" | "desktop";

/** 거래 이력 영역과 제목, 거래 목록의 행을 역할과 글자로 찾음 */
export function c6Parts(page: Page, layout: Layout) {
	const section = page.getByRole("region", { name: "거래 이력" });
	return {
		section,
		title: section.getByRole("heading", { name: "거래 이력" }),
		table: section.getByRole("table", { name: "거래 목록" }),
		headers: section.getByRole("columnheader"),
		headerRow: section
			.getByRole("row")
			.filter({ has: page.getByRole("columnheader") }),
		rows:
			layout === "mobile"
				? section.getByRole("listitem")
				: section.getByRole("row").filter({ has: page.getByRole("cell") }),
	};
}

/** 모바일 섹션 껍데기: padding 위 20 좌우 16 아래 24, 제목 글자와 위치 */
export async function c6CheckMobileSection(
	t: T,
	tk: C6Tokens,
	secX: number,
	secW: number,
) {
	const p = c6Parts(t.page, "mobile");
	t.eq("보이는 거래 이력 섹션 개수", await p.section.count(), 1);
	const section = await rectOf(p.section);
	const title = await rectOf(p.title);
	const style = await readStyle(p.section, [
		"padding-top",
		"padding-right",
		"padding-bottom",
		"padding-left",
		"border-top-width",
		"background-color",
	]);
	const titleStyle = await readStyle(p.title, [
		"font-size",
		"line-height",
		"font-weight",
		"color",
	]);
	t.near("섹션 x", section.x, secX, 1);
	t.near("섹션 w", section.w, secW, 1);
	t.eq(
		"섹션 padding 위20 좌우16 아래24",
		[
			style["padding-top"],
			style["padding-right"],
			style["padding-bottom"],
			style["padding-left"],
		],
		["20px", "16px", "24px", "16px"],
	);
	t.eq("섹션 border 없음", style["border-top-width"], "0px");
	t.color(
		"섹션 배경 bg.layerDefault",
		style["background-color"],
		hexToRgb(tk.layerDefault),
	);
	t.near("제목 x", title.x, secX + 16, 1);
	t.near("제목 y", title.y, section.y + 20, 1);
	t.near("제목 h", title.h, 24, 0.5);
	t.eq(
		"제목 글자 18/24 bold",
		[
			titleStyle["font-size"],
			titleStyle["line-height"],
			titleStyle["font-weight"],
		],
		["18px", "24px", "700"],
	);
	t.color("제목 색 fg.neutral", titleStyle.color, hexToRgb(tk.fgNeutral));
}

/** 데스크톱 섹션 껍데기: 카드 padding 28/32, 둥글기 20, 1px border */
export async function c6CheckDesktopSection(t: T, tk: C6Tokens) {
	const p = c6Parts(t.page, "desktop");
	t.eq("보이는 거래 이력 섹션 개수", await p.section.count(), 1);
	const section = await rectOf(p.section);
	const title = await rectOf(p.title);
	const style = await readStyle(p.section, [
		"padding-top",
		"padding-right",
		"padding-bottom",
		"padding-left",
		"border-top-left-radius",
		"border-top-width",
		"border-top-color",
		"background-color",
	]);
	const titleStyle = await readStyle(p.title, [
		"font-size",
		"line-height",
		"font-weight",
		"color",
	]);
	t.near("카드 x", section.x, 144, 1);
	t.near("카드 w", section.w, 748, 1);
	t.eq(
		"카드 padding 위28 좌우32 아래28",
		[
			style["padding-top"],
			style["padding-right"],
			style["padding-bottom"],
			style["padding-left"],
		],
		["28px", "32px", "28px", "32px"],
	);
	t.eq("카드 둥글기 20", style["border-top-left-radius"], "20px");
	t.eq("카드 border 1px", style["border-top-width"], "1px");
	t.color(
		"카드 border stroke.neutralMuted",
		style["border-top-color"],
		t.tokens.strokeMuted,
	);
	t.color(
		"카드 배경 bg.layerDefault",
		style["background-color"],
		hexToRgb(tk.layerDefault),
	);
	t.near("제목 x (카드 x + border 1 + padding 32)", title.x, 144 + 1 + 32, 1);
	t.near(
		"제목 y (카드 y + border 1 + padding 28)",
		title.y,
		section.y + 1 + 28,
		1,
	);
	t.near("제목 h", title.h, 27, 0.5);
	t.eq(
		"제목 글자 20/27 bold",
		[
			titleStyle["font-size"],
			titleStyle["line-height"],
			titleStyle["font-weight"],
		],
		["20px", "27px", "700"],
	);
	t.color("제목 색 fg.neutral", titleStyle.color, hexToRgb(tk.fgNeutral));
}

/** 마지막 행 아래 끝과 섹션 아래 끝의 간격 */
export async function c6CheckDealsBottom(t: T, layout: Layout, pad: number) {
	const p = c6Parts(t.page, layout);
	const last = await rectOf(p.rows.last());
	const section = await rectOf(p.section);
	t.near(
		`마지막 행 아래 끝과 섹션 아래 끝 간격 ${pad}`,
		section.b - last.b,
		pad,
		1,
	);
}

async function textStyle(locator: Locator) {
	const style = await readStyle(locator, [
		"font-size",
		"line-height",
		"font-weight",
		"color",
		"text-decoration-line",
	]);
	return {
		fs: style["font-size"],
		lh: style["line-height"],
		fw: style["font-weight"],
		color: style.color,
		td: style["text-decoration-line"],
	};
}

/** 거래 행 하나의 글자, Seed Badge 글자, 금액 스타일 (모바일과 데스크톱 공통). 배지 글자 기대값은 Seed 토큰 CSS 변수를 브라우저에서 풀어 얻음 */
async function checkRowStyle(
	t: T,
	row: Locator,
	exp: DealExpectation,
	tk: C6Tokens,
	label: string,
	sizes: { amountFs: string; amountLh: string; metaFs: string; metaLh: string },
) {
	const badge = await seedBadgeStyle(
		t.page,
		exp.kind as "jeonse" | "wolse" | "sale",
	);
	const type = row.getByText(exp.type, { exact: true });
	const date = row.getByText(exp.date, { exact: true });
	const area = row.getByText(exp.area, { exact: true });
	const amount = row.getByText(exp.amount, { exact: true });
	for (const [what, locator] of [
		["배지", type],
		["날짜", date],
		["면적", area],
		["금액", amount],
	] as const) {
		t.eq(`${label} ${what} 글자가 하나`, await locator.count(), 1);
	}
	const typeStyle = await textStyle(type);
	t.color(`${label} 구분 배지 글자 색`, typeStyle.color, badge.color);
	t.eq(
		`${label} 구분 배지 글자 Seed Badge medium weak 크기, 줄 높이, 굵기`,
		[typeStyle.fs, typeStyle.lh, typeStyle.fw],
		[badge.fontSize, badge.lineHeight, badge.fontWeight],
	);
	const cancelledBadge = row.getByText("해제", { exact: true });
	t.eq(
		`${label} 해제 배지 개수`,
		await cancelledBadge.count(),
		exp.cancelled ? 1 : 0,
	);
	if (exp.cancelled) {
		const cancelled = await textStyle(cancelledBadge);
		const cancelledExpected = await seedBadgeStyle(t.page, "cancelled");
		t.color(
			`${label} 해제 배지 글자 fg.critical`,
			cancelled.color,
			cancelledExpected.color,
		);
		t.eq(
			`${label} 해제 배지 글자 Seed Badge medium outline 크기, 줄 높이, 굵기`,
			[cancelled.fs, cancelled.lh, cancelled.fw],
			[
				cancelledExpected.fontSize,
				cancelledExpected.lineHeight,
				cancelledExpected.fontWeight,
			],
		);
	}
	const dateStyle = await textStyle(date);
	const areaStyle = await textStyle(area);
	const amountStyle = await textStyle(amount);
	t.eq(
		`${label} 날짜 글자 크기, 줄 높이, 굵기`,
		[dateStyle.fs, dateStyle.lh, dateStyle.fw],
		[sizes.metaFs, sizes.metaLh, "400"],
	);
	t.eq(
		`${label} 면적 글자 크기, 줄 높이, 굵기`,
		[areaStyle.fs, areaStyle.lh, areaStyle.fw],
		[sizes.metaFs, sizes.metaLh, "400"],
	);
	t.eq(
		`${label} 금액 글자 크기, 줄 높이, 굵기`,
		[amountStyle.fs, amountStyle.lh, amountStyle.fw],
		[sizes.amountFs, sizes.amountLh, "700"],
	);
	t.color(
		`${label} 면적 색 fg.neutralMuted`,
		areaStyle.color,
		hexToRgb(tk.fgMuted),
	);
	t.color(
		`${label} 금액 색 ${exp.cancelled ? "fg.neutralSubtle" : "fg.neutral"}`,
		amountStyle.color,
		hexToRgb(exp.cancelled ? tk.fgSubtle : tk.fgNeutral),
	);
	t.eq(
		`${label} 금액 취소선`,
		amountStyle.td,
		exp.cancelled ? "line-through" : "none",
	);
	t.eq(`${label} 날짜 취소선 없음`, dateStyle.td, "none");
}

/** 모바일 목록 항목 (설계 2절 거래 목록 모바일) */
export async function c6CheckMobileDeals(
	t: T,
	exp: DealExpectation[],
	tk: C6Tokens,
	secX: number,
	secW: number,
) {
	const p = c6Parts(t.page, "mobile");
	t.eq("거래 이력 섹션이 보임", await p.section.count(), 1);
	t.eq("모바일에서 table이 없음", await p.table.count(), 0);
	t.eq("모바일 목록 항목 수", await p.rows.count(), exp.length);
	const rowW = secW - 32;
	let before: Rect | null = null;
	for (const [i, e] of exp.entries()) {
		const row = p.rows.nth(i);
		const label = `행 ${i} ${e.date} ${e.type}`;
		const box = await rectOf(row);
		t.near(`${label} x`, box.x, secX + 16, 1);
		t.near(`${label} w`, box.w, rowW, 1);
		t.near(
			`${label} h (padding 14 + 배지 20 + 간격 6 + 날짜 18 + padding 14 + border 1)`,
			box.h,
			73,
			0.5,
		);
		if (before) t.near(`${label} 위 행 바로 아래`, box.y, before.b, 0.5);
		before = box;
		const date = await rectOf(row.getByText(e.date, { exact: true }));
		const area = await rectOf(row.getByText(e.area, { exact: true }));
		const amount = await rectOf(row.getByText(e.amount, { exact: true }));
		const type = await rectOf(row.getByText(e.type, { exact: true }));
		t.near(`${label} 날짜 x`, date.x - box.x, 0, 0.5);
		t.near(
			`${label} 날짜 세로 가운데 (14 + 20 + 6 + 9)`,
			date.y + date.h / 2 - box.y,
			49,
			1,
		);
		t.near(`${label} 면적 x (날짜 오른쪽 + 8)`, area.x, date.r + 8, 1);
		t.near(`${label} 면적 세로 가운데`, area.y + area.h / 2 - box.y, 49, 1);
		t.near(`${label} 금액 오른쪽 끝이 행 오른쪽 끝`, amount.r - box.x, rowW, 1);
		t.near(
			`${label} 금액 세로 가운데 (왼쪽 묶음 가운데 14 + 22)`,
			amount.y + amount.h / 2 - box.y,
			36,
			1,
		);
		t.near(`${label} 구분 배지 글자 위쪽`, type.y - box.y, 14 + 2, 1);
		t.ok(
			`${label} 금액이 행 폭의 55% 이하`,
			amount.w <= rowW * 0.55 + 0.5,
			amount.w,
			`≤ ${(rowW * 0.55).toFixed(1)}`,
		);
		t.ok(
			`${label} 왼쪽 묶음과 금액 간격 12 이상`,
			amount.x - area.r >= 11.5,
			amount.x - area.r,
			"≥ 12",
		);
		await checkRowStyle(t, row, e, tk, label, {
			amountFs: "16px",
			amountLh: "22px",
			metaFs: "13px",
			metaLh: "18px",
		});
	}
}

/** 데스크톱 표 (캔버스: 열 110 250 90 1fr, 열 간격 16) */
export async function c6CheckDesktopDeals(
	t: T,
	exp: DealExpectation[],
	tk: C6Tokens,
	rowX: number,
	rowW: number,
) {
	const p = c6Parts(t.page, "desktop");
	t.eq("거래 이력 섹션이 보임", await p.section.count(), 1);
	t.eq("table 개수와 이름", await p.table.count(), 1);
	t.eq(
		"머리 행과 거래 행 수",
		[await p.headerRow.count(), await p.rows.count()],
		[1, exp.length],
	);
	t.eq(
		"desktop 표 머리 문구와 순서",
		(await p.headers.allTextContents()).map((text) => text.trim()),
		DEAL_COLUMNS,
	);
	const header = await rectOf(p.headerRow);
	t.near("머리 x", header.x, rowX, 1);
	t.near("머리 w", header.w, rowW, 1);
	t.near(
		"머리 h (padding 10 + 줄 18 + padding 10 + border 1)",
		header.h,
		39,
		0.5,
	);
	const xs = [0, 126, 392];
	for (const [i, name] of DEAL_COLUMNS.entries()) {
		const cell = p.headers.nth(i).getByText(name, { exact: true });
		const box = await rectOf(cell);
		const style = await textStyle(cell);
		t.eq(
			`머리 ${name} 글자 13/18 400`,
			[style.fs, style.lh, style.fw],
			["13px", "18px", "400"],
		);
		t.color(
			`머리 ${name} 색 fg.neutralMuted`,
			style.color,
			hexToRgb(tk.fgMuted),
		);
		t.near(
			`머리 ${name} 세로 가운데 (padding 10 + 9)`,
			box.y + box.h / 2 - header.y,
			19,
			1,
		);
		if (i < 3) t.near(`머리 ${name} x`, box.x - header.x, xs[i], 0.5);
		else
			t.near(
				"머리 금액 오른쪽 끝이 표 오른쪽 끝(오른쪽 정렬)",
				box.r - header.x,
				rowW,
				1,
			);
	}
	let before: Rect = header;
	for (const [i, e] of exp.entries()) {
		const row = p.rows.nth(i);
		const label = `행 ${i} ${e.date} ${e.type}`;
		const box = await rectOf(row);
		t.near(`${label} x`, box.x, rowX, 1);
		t.near(`${label} w`, box.w, rowW, 1);
		t.near(
			`${label} h (padding 14 + 글자 줄 높이 22 + padding 14 + border 1)`,
			box.h,
			51,
			0.5,
		);
		t.near(`${label} 위 행 바로 아래`, box.y, before.b, 0.5);
		before = box;
		const cells = row.getByRole("cell");
		const cellBoxes: Rect[] = [];
		for (let k = 0; k < 4; k++) cellBoxes.push(await rectOf(cells.nth(k)));
		const cellXs = [0, 126, 392, 498];
		const cellWs = [110, 250, 90, rowW - 498];
		for (const [k, cell] of cellBoxes.entries()) {
			t.near(`${label} 칸 ${k} x`, cell.x - box.x, cellXs[k], 0.5);
			t.near(`${label} 칸 ${k} w`, cell.w, cellWs[k], 1);
		}
		const date = await rectOf(row.getByText(e.date, { exact: true }));
		const area = await rectOf(row.getByText(e.area, { exact: true }));
		const amount = await rectOf(row.getByText(e.amount, { exact: true }));
		t.near(`${label} 날짜 x`, date.x - box.x, 0, 0.5);
		t.near(`${label} 날짜 세로 가운데`, date.y + date.h / 2 - box.y, 25, 1);
		t.near(`${label} 면적 x`, area.x - box.x, 392, 0.5);
		t.near(`${label} 면적 세로 가운데`, area.y + area.h / 2 - box.y, 25, 1);
		t.near(`${label} 금액 오른쪽 끝이 행 오른쪽 끝`, amount.r - box.x, rowW, 1);
		t.near(`${label} 금액 세로 가운데`, amount.y + amount.h / 2 - box.y, 25, 1);
		const date2 = await textStyle(row.getByText(e.date, { exact: true }));
		t.color(`${label} 날짜 색 fg.neutral`, date2.color, hexToRgb(tk.fgNeutral));
		await checkRowStyle(t, row, e, tk, label, {
			amountFs: "15px",
			amountLh: "22px",
			metaFs: "15px",
			metaLh: "22px",
		});
	}
}

export { MOBILE_COLUMN };
