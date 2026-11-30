// S2 건물 상세 C9 거래 이력: 마커 구분, 범례
// 기대값 출처: 화면 기획서 S2 3번 행(범례 전세, 매매, 갱신, 해제와 "월세는 목록에서 확인해요"), PRD 4절(전세와 매매만 거래 1건당 점 1개, 갱신 거래와 해제 거래를 서로 구분), 캔버스 보드 S2(Mobile|Desktop)(Default|NoLoc)와 Dark* 보드의 범례 세로 간격

import { C8_COLORS, C8_ID_LIST } from "../support/buildingDetail/c8Fixtures";
import { chartOf } from "../support/buildingDetail/chartLocators";
import { type Rect, rectOf } from "../support/buildingDetail/measure";
import { type Theme, TOKENS } from "../support/buildingDetail/tokens";
import { buildingPath } from "../support/buildingId";
import { caseId } from "../support/caseId";
import { readStyle } from "../support/policy/readStyle";
import { test } from "../support/test";
import { DESKTOP, MOBILE } from "../support/viewports";

const THEMES: Theme[] = ["light", "dark"];

const LAYOUTS = [
	["모바일", MOBILE, "mobile"],
	["데스크톱", DESKTOP, "desktop"],
] as const;

// 범례 높이, 범례 아래 끝과 그래프 위 끝 사이 간격(캔버스 측정값)
const C9_LAYOUT = {
	mobile: { legendH: 18, gridGap: 12 },
	desktop: { legendH: 18, gridGap: 14 },
};
const LEGEND_TEXTS = ["전세", "매매", "갱신", "해제"];
const LEGEND_NOTE = "월세는 목록에서 확인해요";

// 범례 항목 네 개와 보조 문구의 문구, 순서, 위치
for (const [layoutIndex, [name, vp, layout]] of LAYOUTS.entries()) {
	for (const [themeIndex, theme] of THEMES.entries()) {
		test.describe(`${vp.width}x${vp.height} ${theme} 범례`, () => {
			test.use({ viewport: vp, colorScheme: theme });

			for (const [idIndex, id] of C8_ID_LIST.entries()) {
				test(`${caseId("C9", 1 + layoutIndex * 2 * C8_ID_LIST.length + themeIndex * C8_ID_LIST.length + idIndex)} ${name} ${theme} id ${id}의 범례 항목 네 개와 보조 문구가 문구, 순서, 위치, 글자 색이 캔버스와 같음`, async ({
					t,
				}) => {
					await t.goto(buildingPath(id));
					const chart = chartOf(t.page);
					const L = C9_LAYOUT[layout];
					const texts = [...LEGEND_TEXTS, LEGEND_NOTE];
					const boxes: Rect[] = [];
					for (const text of texts) {
						boxes.push(await rectOf(chart.legendItem(text)));
					}
					const graph = await rectOf(chart.graph);
					for (const [index, box] of boxes.entries()) {
						const prev = boxes[index - 1];
						if (!prev) continue;
						t.ok(
							`"${texts[index]}"가 앞 항목 오른쪽에 있음`,
							box.x >= prev.r,
							box.x,
							`≥ ${prev.r}`,
						);
						t.near(
							`"${texts[index]}" 글자 위쪽이 앞 항목과 같음`,
							box.y,
							prev.y,
							1,
						);
					}
					t.near("범례 높이", boxes[0]?.h, L.legendH, 1);
					t.near(
						"범례 아래 끝과 그래프 위 끝 간격",
						graph.y - (boxes[0]?.b ?? Number.NaN),
						L.gridGap,
						1,
					);
					for (const text of LEGEND_TEXTS) {
						const style = await readStyle(chart.legendItem(text), [
							"font-size",
							"line-height",
							"color",
						]);
						t.eq(
							`"${text}" 글자 크기와 줄 높이`,
							[style["font-size"], style["line-height"]],
							["13px", "18px"],
						);
						t.color(
							`"${text}" 글자 색 fg.neutralMuted`,
							style.color,
							TOKENS[theme].fgMuted,
						);
					}
				});
			}
		});
	}
}

// 범례는 한 벌만 보이고 그래프 위에 놓임
for (const [index, [w, layout]] of (
	[
		[1279, "mobile"],
		[1280, "desktop"],
	] as const
).entries()) {
	test.describe(`${w}x900 light 범례 레이아웃`, () => {
		test.use({ viewport: { width: w, height: 900 }, colorScheme: "light" });

		test(`${caseId("C9", 17 + index)} ${w}px에서 범례가 그래프 위에 놓이고 간격이 ${C9_LAYOUT[layout].gridGap}임(${layout})`, async ({
			t,
		}) => {
			await t.goto(buildingPath(1));
			const chart = chartOf(t.page);
			const legend = await rectOf(chart.legendItem("전세"));
			const graph = await rectOf(chart.graph);
			t.ok("범례가 그래프 위", legend.b <= graph.y, legend.b, `≤ ${graph.y}`);
			t.near(
				"범례 아래 끝과 그래프 위 끝 간격",
				graph.y - legend.b,
				C9_LAYOUT[layout].gridGap,
				1,
			);
		});
	});
}

// 점 색 기준값은 캔버스 값이고 접근성 이름이 생기면 점 단위로 확인함
test.describe(`${MOBILE.width}x${MOBILE.height} light 색`, () => {
	test.use({ viewport: MOBILE, colorScheme: "light" });

	test("C9-19 범례 전세와 매매 글자는 같은 색 fg.neutralMuted이고 점 색 기준값은 전세와 매매가 다름", async ({
		t,
	}) => {
		await t.goto(buildingPath(1));
		const chart = chartOf(t.page);
		for (const text of ["전세", "매매"]) {
			const style = await readStyle(chart.legendItem(text), ["color"]);
			t.color(`${text} 글자 색`, style.color, TOKENS.light.fgMuted);
		}
		t.ok(
			"점 색 기준값이 서로 다름",
			C8_COLORS.light.jeonse !== C8_COLORS.light.sale,
			C8_COLORS.light,
			"전세와 매매가 다른 색",
		);
	});
});

test.describe("320x700 light", () => {
	test.use({ viewport: { width: 320, height: 700 }, colorScheme: "light" });

	test("C9-20 320px에서 id 1, 4의 범례 항목이 모두 화면 안에 있고 가로 스크롤이 없음", async ({
		t,
	}) => {
		for (const id of C8_ID_LIST) {
			await t.goto(buildingPath(id));
			const chart = chartOf(t.page);
			for (const text of [...LEGEND_TEXTS, LEGEND_NOTE]) {
				const box = await rectOf(chart.legendItem(text));
				t.ok(
					`id ${id} "${text}"가 화면 안`,
					box.x >= 0 && box.r <= 320,
					[box.x, box.r],
					"0 이상 320 이하",
				);
			}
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
