import type { Page } from "@playwright/test";
import { readStyle } from "../policy/readStyle";
import { MOBILE_COLUMN } from "../viewports";
import { C6_TOKENS } from "./c6Tokens";
import {
	C10_AREA,
	C10_LABELS,
	C10_NAMES,
	C10_OPTIONS,
	type C10Cond,
} from "./c10Fixtures";
import { hexToRgb } from "./hexToRgb";
import type { T } from "./makeT";
import { type Rect, rectOf } from "./measure";

type Layout = "mobile" | "desktop";

/** 주변 전월세 거래 영역과 그 안의 제목, 선택 상자, 라벨, 면적 고정 줄을 역할과 글자로 찾음 */
export function c10Parts(page: Page) {
	const section = page.getByRole("region", { name: "주변 전월세 거래" });
	return {
		section,
		title: section.getByRole("heading", { name: "주변 전월세 거래" }),
		dealHistory: page.getByRole("region", { name: "거래 이력" }),
		trigger: (name: keyof typeof C10_LABELS) =>
			section.getByRole("combobox", { name: C10_LABELS[name] }),
		label: (name: keyof typeof C10_LABELS) =>
			section.getByText(C10_LABELS[name], { exact: true }).first(),
		area: section.getByText(C10_AREA, { exact: true }),
	};
}

/** 필터 골격: 제목, 그룹 라벨, 선택 상자의 이름과 지금 값 문구. 2026-11-09 피드백 9번 */
export async function c10CheckFilterContent(
	t: T,
	cond: C10Cond,
	label: string,
) {
	const p = c10Parts(t.page);
	t.eq(`${label} 보이는 제목 개수`, await p.title.count(), 1);
	t.eq(
		`${label} 제목 문구`,
		((await p.title.textContent()) ?? "").trim(),
		"주변 전월세 거래",
	);
	for (const name of C10_NAMES) {
		const current = C10_OPTIONS[name].find(([, value]) => value === cond[name]);
		const trigger = p.trigger(name);
		t.eq(
			`${label} ${C10_LABELS[name]} 선택 상자가 하나`,
			await trigger.count(),
			1,
		);
		t.eq(
			`${label} ${C10_LABELS[name]} 선택 상자가 지금 값을 보여 줌`,
			((await trigger.textContent()) ?? "").trim(),
			current?.[0],
		);
		t.eq(
			`${label} ${C10_LABELS[name]} 선택 상자가 닫혀 있음`,
			await trigger.getAttribute("aria-expanded"),
			"false",
		);
	}
	t.eq(`${label} 면적 고정 줄`, await p.area.count(), 1);
}

async function groupBoxes(p: ReturnType<typeof c10Parts>) {
	const boxes: {
		name: (typeof C10_NAMES)[number];
		label: Rect;
		trigger: Rect;
	}[] = [];
	for (const name of C10_NAMES) {
		boxes.push({
			name,
			label: await rectOf(p.label(name)),
			trigger: await rectOf(p.trigger(name)),
		});
	}
	return boxes;
}

/** 섹션 껍데기: 위치, 폭, 안쪽 여백, 제목 글자와 위치, 앞 섹션과의 간격 */
export async function c10CheckShell(t: T, layout: Layout, label: string) {
	const tk = C6_TOKENS[t.theme];
	const mobile = layout === "mobile";
	const p = c10Parts(t.page);
	const section = await rectOf(p.section);
	const title = await rectOf(p.title);
	const deal = await rectOf(p.dealHistory);
	const vw = (await t.measure()).vw;
	const sectionStyle = await readStyle(p.section, [
		"padding-top",
		"padding-right",
		"padding-bottom",
		"padding-left",
		"border-top-width",
		"border-top-left-radius",
		"background-color",
	]);
	const titleStyle = await readStyle(p.title, [
		"font-size",
		"line-height",
		"font-weight",
		"color",
	]);
	t.color(
		`${label} 섹션 배경 bg.layerDefault`,
		sectionStyle["background-color"],
		hexToRgb(tk.layerDefault),
	);
	t.color(
		`${label} 제목 색 fg.neutral`,
		titleStyle.color,
		hexToRgb(tk.fgNeutral),
	);
	if (mobile) {
		t.near(`${label} 섹션 x`, section.x, MOBILE_COLUMN.x, 0.5);
		t.near(`${label} 섹션 w`, section.w, vw - 2 * MOBILE_COLUMN.x, 0.5);
		t.eq(
			`${label} 섹션 padding 위20 좌우16 아래24`,
			[
				sectionStyle["padding-top"],
				sectionStyle["padding-right"],
				sectionStyle["padding-bottom"],
				sectionStyle["padding-left"],
			],
			["20px", "16px", "24px", "16px"],
		);
		t.eq(`${label} 섹션 border 없음`, sectionStyle["border-top-width"], "0px");
		t.eq(
			`${label} 제목 글자 18/24 bold`,
			[
				titleStyle["font-size"],
				titleStyle["line-height"],
				titleStyle["font-weight"],
			],
			["18px", "24px", "700"],
		);
		t.near(`${label} 제목 x`, title.x, MOBILE_COLUMN.x + 16, 0.5);
		t.near(`${label} 제목 y`, title.y, section.y + 20, 1);
		t.near(`${label} 제목 h`, title.h, 24, 0.5);
		t.near(`${label} 거래 이력 섹션과의 간격(8 띠)`, section.y - deal.b, 8, 1);
		return;
	}
	t.near(`${label} 카드 x`, section.x, 144, 1);
	t.near(`${label} 카드 w`, section.w, 748, 1);
	t.eq(
		`${label} 카드 padding 위28 좌우32 아래28`,
		[
			sectionStyle["padding-top"],
			sectionStyle["padding-right"],
			sectionStyle["padding-bottom"],
			sectionStyle["padding-left"],
		],
		["28px", "32px", "28px", "32px"],
	);
	t.eq(
		`${label} 카드 둥글기 20`,
		sectionStyle["border-top-left-radius"],
		"20px",
	);
	t.eq(`${label} 카드 border 1px`, sectionStyle["border-top-width"], "1px");
	t.eq(
		`${label} 제목 글자 20/27 bold`,
		[
			titleStyle["font-size"],
			titleStyle["line-height"],
			titleStyle["font-weight"],
		],
		["20px", "27px", "700"],
	);
	t.near(
		`${label} 제목 x(카드 x + border 1 + padding 32)`,
		title.x,
		144 + 1 + 32,
		1,
	);
	t.near(
		`${label} 제목 y(카드 y + border 1 + padding 28)`,
		title.y,
		section.y + 1 + 28,
		1,
	);
	t.near(`${label} 제목 h`, title.h, 27, 0.5);
	t.near(`${label} 거래 이력 카드와 간격 24`, section.y - deal.b, 24, 1);
}

/** 선택 상자 모양과 배치: 높이와 글자 크기, 라벨 글자, 라벨과 선택 상자의 세로 가운데. 2026-11-09 피드백 9번 */
export async function c10CheckTriggers(
	t: T,
	layout: Layout,
	label: string,
	cond: C10Cond = { period: 12, type: "jeonse" },
) {
	const tk = C6_TOKENS[t.theme];
	const height = layout === "mobile" ? 52 : 40;
	const fontSize = layout === "mobile" ? "16px" : "14px";
	const p = c10Parts(t.page);
	for (const name of C10_NAMES) {
		const text = C10_LABELS[name];
		const trigger = await rectOf(p.trigger(name));
		const labelBox = await rectOf(p.label(name));
		const current = C10_OPTIONS[name].find(([, value]) => value === cond[name]);
		const triggerStyle = await readStyle(
			p.trigger(name).getByText(current?.[0] ?? "", { exact: true }),
			["font-size"],
		);
		const labelStyle = await readStyle(p.label(name), [
			"font-size",
			"line-height",
			"font-weight",
			"color",
		]);
		t.near(`${label} ${text} 선택 상자 높이 ${height}`, trigger.h, height, 0.5);
		t.eq(
			`${label} ${text} 선택 상자 글자 크기 ${fontSize}`,
			triggerStyle["font-size"],
			fontSize,
		);
		t.ok(
			`${label} ${text} 라벨이 선택 상자 왼쪽`,
			labelBox.r <= trigger.x,
			labelBox.r,
			`≤ ${trigger.x}`,
		);
		t.near(
			`${label} ${text} 라벨 글자 세로 가운데`,
			labelBox.y + labelBox.h / 2,
			trigger.y + trigger.h / 2,
			1.5,
		);
		t.eq(
			`${label} ${text} 라벨 글자 13/18 regular`,
			[
				labelStyle["font-size"],
				labelStyle["line-height"],
				labelStyle["font-weight"],
			],
			["13px", "18px", "400"],
		);
		t.color(
			`${label} ${text} 라벨 색 fg.neutralMuted`,
			labelStyle.color,
			hexToRgb(tk.fgMuted),
		);
	}
}

/** 필터 배치: 그룹 두 개의 위치와 간격, 면적 고정 줄의 위치와 글자 */
export async function c10CheckFilterLayout(
	t: T,
	layout: Layout,
	label: string,
) {
	const tk = C6_TOKENS[t.theme];
	const mobile = layout === "mobile";
	const p = c10Parts(t.page);
	const title = await rectOf(p.title);
	const groups = await groupBoxes(p);
	const area = p.area;
	const areaBox = await rectOf(area);
	const areaStyle = await readStyle(area, [
		"font-size",
		"line-height",
		"font-weight",
		"color",
	]);
	const first = groups[0];
	const x0 = mobile ? MOBILE_COLUMN.x + 16 : 144 + 1 + 32 + 20;
	t.near(`${label} 첫 그룹 라벨 x`, first?.label.x, x0, 1);
	t.near(
		`${label} 첫 그룹이 제목 아래 ${mobile ? 16 : 20 + 16}`,
		(first?.trigger.y ?? Number.NaN) - (title.y + title.h),
		mobile ? 16 : 20 + 16,
		1.5,
	);
	for (const [index, group] of groups.entries()) {
		const before = groups[index - 1];
		if (!before) continue;
		const sameRow = Math.abs(group.trigger.y - before.trigger.y) < 1;
		if (sameRow) {
			t.near(
				`${label} ${C10_LABELS[group.name]} 그룹과 앞 그룹 가로 간격 ${mobile ? 16 : 28}`,
				group.label.x - before.trigger.r,
				mobile ? 16 : 28,
				1,
			);
		} else {
			t.near(
				`${label} ${C10_LABELS[group.name]} 줄바꿈 그룹 x`,
				group.label.x,
				x0,
				0.5,
			);
			t.near(
				`${label} ${C10_LABELS[group.name]} 줄바꿈 그룹이 앞 그룹 아래 10`,
				group.trigger.y - (before.trigger.y + before.trigger.h),
				10,
				1,
			);
		}
	}
	if (!mobile) {
		t.ok(
			`${label} 그룹 둘이 같은 줄`,
			groups.every(
				(group) => Math.abs(group.trigger.y - (first?.trigger.y ?? 0)) < 0.5,
			),
			groups.map((group) => group.trigger.y),
			"같은 y",
		);
	}
	const last = groups[groups.length - 1];
	const lastBottom = (last?.trigger.y ?? 0) + (last?.trigger.h ?? 0);
	t.near(
		`${label} 면적 줄이 그룹 아래 ${mobile ? 10 : 12}`,
		areaBox.y - lastBottom,
		mobile ? 10 : 12,
		2,
	);
	t.near(
		`${label} 면적 라벨 x`,
		(await rectOf(p.section.getByText("면적", { exact: true }))).x,
		x0,
		1,
	);
	t.eq(
		`${label} 면적 문구 글자 14/20 regular`,
		[
			areaStyle["font-size"],
			areaStyle["line-height"],
			areaStyle["font-weight"],
		],
		["14px", "20px", "400"],
	);
	t.color(
		`${label} 면적 문구 색 fg.neutral`,
		areaStyle.color,
		hexToRgb(tk.fgNeutral),
	);
}

/** 선택지 목록: 선택 상자를 누르면 목록이 열리고, 선택지 문구와 순서가 같고, 지금 값만 선택된 상태이고, Escape로 닫힘. 2026-11-09 피드백 9번 */
export async function c10CheckOptions(t: T, cond: C10Cond, label: string) {
	for (const name of C10_NAMES) {
		const trigger = t.page.getByRole("combobox", { name: C10_LABELS[name] });
		await trigger.click();
		const options = t.page.getByRole("option");
		await options.first().waitFor();
		t.eq(
			`${label} ${C10_LABELS[name]} 선택 상자가 열림`,
			await trigger.getAttribute("aria-expanded"),
			"true",
		);
		t.eq(
			`${label} ${C10_LABELS[name]} 선택지 문구와 순서`,
			await options.allTextContents(),
			C10_OPTIONS[name].map(([text]) => text),
		);
		const selected: string[] = [];
		for (const option of await options.all()) {
			if ((await option.getAttribute("aria-selected")) === "true") {
				selected.push(((await option.textContent()) ?? "").trim());
			}
		}
		t.eq(
			`${label} ${C10_LABELS[name]} 선택된 선택지`,
			selected,
			C10_OPTIONS[name]
				.filter(([, value]) => value === cond[name])
				.map(([text]) => text),
		);
		await t.page.keyboard.press("Escape");
		await options.first().waitFor({ state: "hidden" });
		t.eq(
			`${label} ${C10_LABELS[name]} Escape로 닫힘`,
			await trigger.getAttribute("aria-expanded"),
			"false",
		);
	}
}
