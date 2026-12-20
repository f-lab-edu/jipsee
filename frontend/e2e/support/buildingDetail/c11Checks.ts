import type { Page } from "@playwright/test";
import { readStyle } from "../policy/readStyle";
import { C6_TOKENS } from "./c6Tokens";
import {
	C11_BASE,
	C11_HEADS,
	C11_NOTICE,
	C11_SUMMARY,
	type C11Row,
} from "./c11Fixtures";
import { hexToRgb } from "./hexToRgb";
import type { T } from "./makeT";
import { readTextMetrics, rectOf } from "./measure";
import { seedBadgeStyle } from "./seedBadgeStyle";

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
		filter: section.locator(`[data-area="nearby-filter-${layout}"]`),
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
	const filterBox = await rectOf(p.filter);
	t.near(`${label} 문구 x가 안쪽 왼쪽 끝`, summaryBox.x, b.l, 1);
	t.near(`${label} 기준 월 오른쪽 끝이 안쪽 오른쪽 끝`, baseBox.r, b.r, 1);
	// 모바일 건수 줄은 위 padding 4가 있어 글자 상자 위에서 4 더 올라감
	t.near(
		`${label} 줄이 필터 바로 아래 ${mob ? 16 : 20}`,
		summaryBox.y - (mob ? 4 : 0) - filterBox.b,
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
	const isWolse = t.page.url().includes("type=wolse");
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
		const links = row.getByRole("link");
		t.eq(`${prefix} 링크 개수`, await links.count(), 1);
		t.eq(
			`${prefix} 링크 주소가 그 거래 건물 상세`,
			await links.first().getAttribute("href"),
			`/buildings/${encodeURIComponent(`11440-망원동-${(isWolse ? 200 : 100) + index + 1}-1`)}`,
		);
		const chipStyle = await readStyle(row.getByText(chip, { exact: true }), [
			"color",
		]);
		t.color(
			`${prefix} 구분 칩 글자 색이 거래 이력 ${isWolse ? "월세" : "전세"} 구분 뱃지와 같음`,
			chipStyle.color,
			(await seedBadgeStyle(t.page, isWolse ? "wolse" : "jeonse")).color,
		);
		if (layout === "desktop") {
			const cells = row.getByRole("cell");
			t.eq(`${prefix} cell 개수`, await cells.count(), 5);
			const widths: number[] = [];
			for (let k = 1; k < 5; k++) {
				widths.push((await rectOf(cells.nth(k))).w);
			}
			t.eq(
				`${prefix} 구분 80, 계약 110, 면적 90, 금액 200 열 너비`,
				widths.map(Math.round),
				[80, 110, 90, 200],
			);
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

/** 주변 전월세 거래 영역에 확정일자 안내와 면적 고정 문구가 없음 */
export async function c11CheckNoNotice(t: T, layout: Layout, label: string) {
	const p = c11Parts(t.page, layout);
	t.eq(`${label} 확정일자 안내 개수`, await p.confirmed.count(), 0);
	t.eq(
		`${label} 확정일자 안내 문구 개수`,
		await p.section.getByText(C11_NOTICE, { exact: true }).count(),
		0,
	);
	t.eq(`${label} 면적 고정 문구 개수`, await p.area.count(), 0);
}
