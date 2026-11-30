// S2 건물 상세 C8 거래 이력: 점 그래프
// 기대값 출처: 화면 기획서 S2 3번 행, 설계 5절, 캔버스 보드 S2(Mobile|Desktop)(Default|NoLoc)와 Dark* 보드. 축 문구는 건물별로 캔버스 값을 적음(축 계산식을 다시 계산하지 않음)
// 점은 접근성 트리에 하나씩 노출되지 않아 그래프를 role=img의 이름(전세 N건, 매매 M건)으로 확인함

import {
	C8_AXES,
	C8_DEALS,
	C8_ID_LIST,
	C8_SET,
	type ChartDeal,
} from "../support/buildingDetail/c8Fixtures";
import { chartOf } from "../support/buildingDetail/chartLocators";
import { rectOf } from "../support/buildingDetail/measure";
import { type Theme, TOKENS } from "../support/buildingDetail/tokens";
import { buildingPath } from "../support/buildingId";
import { caseId } from "../support/caseId";
import { readStyle } from "../support/policy/readStyle";
import { test } from "../support/test";
import { DESKTOP, MOBILE } from "../support/viewports";

const THEMES: Theme[] = ["light", "dark"];

// 그래프 높이, 글자 크기와 줄 높이, 축 문구의 그래프 위쪽 기준 y(캔버스 측정값)
const C8_LAYOUT = {
	mobile: {
		h: 160,
		fs: "11px",
		lh: "14px",
		yLabelY: [-7, 66, 139],
		xLabelY: 167,
	},
	desktop: {
		h: 220,
		fs: "12px",
		lh: "14px",
		yLabelY: [-8, 95, 198],
		xLabelY: 226,
	},
};

const LAYOUTS = [
	["모바일", MOBILE, "mobile"],
	["데스크톱", DESKTOP, "desktop"],
] as const;

const N = C8_ID_LIST.length;

function dealsOf(id: number): ChartDeal[] {
	return C8_DEALS[C8_SET[id] ?? ""] ?? [];
}
function axesOf(id: number) {
	return C8_AXES[C8_SET[id] ?? ""] ?? { y: [], x: [] };
}
function labelOf(deals: ChartDeal[]) {
	const jeonse = deals.filter((deal) => deal.kind === "jeonse").length;
	return `거래 금액 점 그래프, 전세 ${jeonse}건, 매매 ${deals.length - jeonse}건`;
}

for (const [layoutIndex, [name, vp, layout]] of LAYOUTS.entries()) {
	for (const [themeIndex, theme] of THEMES.entries()) {
		test.describe(`${vp.width}x${vp.height} ${theme}`, () => {
			test.use({ viewport: vp, colorScheme: theme });

			for (const [idIndex, id] of C8_ID_LIST.entries()) {
				test(`${caseId("C8", 1 + layoutIndex * 2 * N + themeIndex * N + idIndex)} ${name} ${theme} id ${id}의 그래프가 이름에 전세와 매매 건수를 담고 높이가 ${C8_LAYOUT[layout].h}임`, async ({
					t,
				}) => {
					await t.goto(buildingPath(id));
					const { graph } = chartOf(t.page);
					t.eq(
						"이름",
						await graph.getAttribute("aria-label"),
						labelOf(dealsOf(id)),
					);
					t.near("높이", (await rectOf(graph)).h, C8_LAYOUT[layout].h, 1);
				});
			}
		});
	}
}

// 세로축 금액 세 개와 가로축 연도의 문구, 위치, 글자 모양
for (const [layoutIndex, [name, vp, layout]] of LAYOUTS.entries()) {
	for (const [themeIndex, theme] of THEMES.entries()) {
		test.describe(`${vp.width}x${vp.height} ${theme} 축`, () => {
			test.use({ viewport: vp, colorScheme: theme });

			for (const [idIndex, id] of C8_ID_LIST.entries()) {
				test(`${caseId("C8", 9 + layoutIndex * 2 * N + themeIndex * N + idIndex)} ${name} ${theme} id ${id}의 y 값 세 개와 x 연도 글자의 문구, 위치, 글자 모양이 캔버스와 같음`, async ({
					t,
				}) => {
					await t.goto(buildingPath(id));
					const chart = chartOf(t.page);
					const L = C8_LAYOUT[layout];
					const graph = await rectOf(chart.graph);
					const axes = axesOf(id);
					for (const [index, text] of axes.y.entries()) {
						const label = chart.axisLabel(text);
						const box = await rectOf(label);
						t.near(`y 값 ${text} 위쪽`, box.y - graph.y, L.yLabelY[index], 1);
						const style = await readStyle(label, [
							"font-size",
							"line-height",
							"color",
						]);
						t.eq(
							`y 값 ${text} 크기와 줄 높이`,
							[style["font-size"], style["line-height"]],
							[L.fs, L.lh],
						);
						t.color(
							`y 값 ${text} 색 fg.neutralMuted`,
							style.color,
							TOKENS[theme].fgMuted,
						);
					}
					for (const text of axes.x) {
						const label = chart.axisLabel(text);
						const box = await rectOf(label);
						t.near(`x 연도 ${text} 위쪽`, box.y - graph.y, L.xLabelY, 1);
						const style = await readStyle(label, ["font-size", "color"]);
						t.eq(`x 연도 ${text} 크기`, style["font-size"], L.fs);
						t.color(
							`x 연도 ${text} 색 fg.neutralMuted`,
							style.color,
							TOKENS[theme].fgMuted,
						);
					}
				});
			}
		});
	}
}

// 한 레이아웃의 그래프만 보임
for (const [index, [w, layout]] of (
	[
		[1279, "mobile"],
		[1280, "desktop"],
	] as const
).entries()) {
	test.describe(`${w}x900 light`, () => {
		test.use({ viewport: { width: w, height: 900 }, colorScheme: "light" });

		test(`${caseId("C8", 25 + index)} ${w}px에서 그래프가 ${layout === "mobile" ? "모바일" : "데스크톱"} 크기로 하나만 보임`, async ({
			t,
		}) => {
			await t.goto(buildingPath(1));
			const { graph } = chartOf(t.page);
			t.eq("보이는 그래프 개수", await graph.count(), 1);
			t.near("그래프 높이", (await rectOf(graph)).h, C8_LAYOUT[layout].h, 1);
		});
	});
}

test.describe(`${MOBILE.width}x${MOBILE.height} light`, () => {
	test.use({ viewport: MOBILE, colorScheme: "light" });

	test("C8-27 ?type=wolse가 붙어도 id 1의 그래프는 기본과 같음", async ({
		t,
	}) => {
		await t.goto(`${buildingPath(1)}?type=wolse`);
		t.eq(
			"이름",
			await chartOf(t.page).graph.getAttribute("aria-label"),
			labelOf(dealsOf(1)),
		);
	});
});

test.describe("320x700 light", () => {
	test.use({ viewport: { width: 320, height: 700 }, colorScheme: "light" });

	test("C8-28 320px에서 id 1, 4의 그래프가 가로 스크롤 없이 들어오고 점이 6개, 3개임", async ({
		t,
	}) => {
		for (const id of [1, 4]) {
			await t.goto(buildingPath(id));
			const { graph } = chartOf(t.page);
			t.eq(
				`id ${id} 이름`,
				await graph.getAttribute("aria-label"),
				labelOf(dealsOf(id)),
			);
			const m = await t.measure();
			t.ok(
				`id ${id} 가로 스크롤`,
				m.scrollW <= m.vw,
				m.scrollW,
				`문서 폭 ≤ ${m.vw}`,
			);
		}
	});
});
