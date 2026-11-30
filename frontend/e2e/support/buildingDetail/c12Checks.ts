import type { Locator, Page } from "@playwright/test";
import { readStyle } from "../policy/readStyle";
import { C12_BODY, C12_TOKENS, type C12State } from "./c12Fixtures";
import { hexToRgb } from "./hexToRgb";
import type { T } from "./makeT";
import { rectOf } from "./measure";

type Layout = "mobile" | "desktop";

/** 주변 전월세 거래 영역과 그 안의 건수 줄, 안내 상자 */
export function nearbySection(page: Page) {
	const section = page.getByRole("region", { name: "주변 전월세 거래" });
	const notes = section.getByRole("note");
	return {
		section,
		notes,
		notice: notes.filter({ hasNotText: "확정일자" }),
		confirmed: notes.filter({ hasText: "확정일자" }),
		summary: section.getByText(/^조건에 맞는 거래 .*건을 찾았어요/),
		count: section.getByText(/^\d+건$/),
		items: section.getByRole("listitem"),
		rows: section.getByRole("row").filter({ has: page.getByRole("cell") }),
	};
}

async function textInfo(locator: Locator) {
	const style = await readStyle(locator, [
		"font-size",
		"line-height",
		"font-weight",
		"color",
	]);
	return { rect: await rectOf(locator), style };
}

/** 조건 확장 안내 상자의 문구, 글자, 색, 모양, 위치를 확인함 */
export async function c12CheckNotice(
	t: T,
	layout: Layout,
	st: C12State,
	label: string,
) {
	const k = C12_TOKENS[t.theme];
	const mob = layout === "mobile";
	const { section, notice } = nearbySection(t.page);
	t.eq(`${label} 조건 확장 안내 개수`, await notice.count(), 1);
	const box = await rectOf(notice);
	const sectionBox = await rectOf(section);
	const title = notice.getByText(st.title ?? "", { exact: true });
	const body = notice.getByText(C12_BODY, { exact: true });
	const titleInfo = await textInfo(title);
	const bodyInfo = await textInfo(body);
	t.eq(
		`${label} 제목 글자 14/20 bold`,
		[
			titleInfo.style["font-size"],
			titleInfo.style["line-height"],
			titleInfo.style["font-weight"],
		],
		["14px", "20px", "700"],
	);
	t.eq(
		`${label} 본문 글자 14/20 regular`,
		[
			bodyInfo.style["font-size"],
			bodyInfo.style["line-height"],
			bodyInfo.style["font-weight"],
		],
		["14px", "20px", "400"],
	);
	const boxStyle = await readStyle(notice, [
		"background-color",
		"border-top-left-radius",
		"padding-top",
		"padding-right",
		"padding-bottom",
		"padding-left",
	]);
	t.color(
		`${label} 배경 bg.warningWeak`,
		boxStyle["background-color"],
		hexToRgb(k.bg),
	);
	t.color(
		`${label} 제목 글자색 fg.warningContrast`,
		titleInfo.style.color,
		hexToRgb(k.fg),
	);
	t.color(
		`${label} 본문 글자색 fg.warningContrast`,
		bodyInfo.style.color,
		hexToRgb(k.fg),
	);
	t.eq(`${label} 둥글기 12`, boxStyle["border-top-left-radius"], "12px");
	t.eq(
		`${label} padding ${mob ? "14/16" : "14/18"}`,
		[
			boxStyle["padding-top"],
			boxStyle["padding-right"],
			boxStyle["padding-bottom"],
			boxStyle["padding-left"],
		],
		mob ? ["14px", "16px", "14px", "16px"] : ["14px", "18px", "14px", "18px"],
	);
	// 장식 아이콘은 접근성 트리에 없어 상자 안의 svg로 찾음
	const icon = notice.locator("svg");
	const iconBox = await rectOf(icon);
	const iconSize = mob ? 18 : 20;
	t.eq(
		`${label} 아이콘 aria-hidden`,
		await icon.getAttribute("aria-hidden"),
		"true",
	);
	t.color(
		`${label} 아이콘색`,
		(await readStyle(icon, ["color"])).color,
		hexToRgb(k.fg),
	);
	t.near(`${label} 아이콘 크기`, iconBox.w, iconSize, 0.5);
	t.near(`${label} 아이콘 높이`, iconBox.h, iconSize, 0.5);
	t.near(
		`${label} 아이콘 y(상자 위 + 14${mob ? " + 1" : ""})`,
		iconBox.y,
		box.y + (mob ? 15 : 14),
		0.5,
	);
	t.near(
		`${label} 아이콘 x(상자 x + ${mob ? 16 : 18})`,
		iconBox.x,
		box.x + (mob ? 16 : 18),
		0.5,
	);
	t.near(
		`${label} 문구 x(아이콘 오른쪽 + 10)`,
		titleInfo.rect.x,
		iconBox.r + 10,
		0.5,
	);
	t.near(
		`${label} 본문 x가 제목 x와 같음`,
		bodyInfo.rect.x,
		titleInfo.rect.x,
		0.5,
	);
	t.near(
		`${label} 제목과 본문 간격(줄 20 + 간격 2)`,
		bodyInfo.rect.y - titleInfo.rect.y,
		22,
		0.5,
	);
	t.near(`${label} 상자 높이(14 + 20 + 2 + 20 + 14)`, box.h, 70, 0.5);
	t.ok(`${label} 상자 높이 50 이상`, box.h >= 49.5, box.h, "≥ 50");
	if (mob) {
		t.near(`${label} 상자 x(섹션 x + 16)`, box.x, sectionBox.x + 16, 0.5);
		t.near(`${label} 상자 w(섹션 w - 32)`, box.w, sectionBox.w - 32, 0.5);
	} else {
		t.near(
			`${label} 상자 x(카드 x + border 1 + padding 32)`,
			box.x,
			sectionBox.x + 33,
			0.5,
		);
		t.near(`${label} 상자 w(카드 w - 66)`, box.w, sectionBox.w - 66, 0.5);
	}
	t.ok(
		`${label} 제목과 본문이 한 줄씩`,
		titleInfo.rect.h <= 20 && bodyInfo.rect.h <= 20,
		[titleInfo.rect.h, bodyInfo.rect.h],
		"각 한 줄(≤ 20)",
	);
}

/** 위치: 건수 줄 아래 16/20, 그 아래에 목록(없으면 확정일자 안내) 16/20 */
export async function c12CheckPosition(
	t: T,
	layout: Layout,
	st: C12State,
	label: string,
) {
	const gap = layout === "mobile" ? 16 : 20;
	const parts = nearbySection(t.page);
	const notice = await rectOf(parts.notice);
	const summary = await rectOf(parts.summary);
	const confirmed = await rectOf(parts.confirmed);
	const hasList = (st.count ?? 0) > 0;
	t.near(
		`${label} 건수 줄 아래에서 안내까지 ${gap}`,
		notice.y - summary.b,
		gap,
		0.5,
	);
	if (hasList) {
		const list = await rectOf(layout === "mobile" ? parts.items : parts.rows);
		t.near(
			`${label} 안내 아래에서 목록까지 ${gap}`,
			list.y - notice.b,
			gap,
			0.5,
		);
	} else {
		t.eq(
			`${label} 목록 없음`,
			(await parts.items.count()) + (await parts.rows.count()),
			0,
		);
		t.near(
			`${label} 안내 아래에서 확정일자 안내까지 ${gap}`,
			confirmed.y - notice.b,
			gap,
			0.5,
		);
	}
	t.ok(
		`${label} 순서가 건수 줄, 안내, 확정일자 안내`,
		summary.y < notice.y && notice.y < confirmed.y,
		[summary.y, notice.y, confirmed.y],
		"오름차순",
	);
	t.eq(
		`${label} 섹션 안 note 개수(조건 확장 + 확정일자)`,
		await parts.notes.count(),
		2,
	);
}

/** 섹션 높이: 캔버스 높이 */
export async function c12CheckSection(
	t: T,
	layout: Layout,
	st: C12State,
	label: string,
) {
	const mobile = layout === "mobile";
	const height = mobile ? st.secM : st.secD;
	t.near(
		`${label} 섹션 높이(캔버스 ${mobile ? "" : "+ 카드 테두리 2 "}${height})`,
		(await rectOf(nearbySection(t.page).section)).h,
		height,
		0.5,
	);
}
