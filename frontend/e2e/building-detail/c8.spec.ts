import {
	C8_DEALS,
	C8_ID_LIST,
	C8_SET,
	type ChartDeal,
} from "../support/buildingDetail/c8Fixtures";
import { chartOf } from "../support/buildingDetail/chartLocators";
import { rectOf } from "../support/buildingDetail/measure";
import type { Theme } from "../support/buildingDetail/tokens";
import { buildingPath } from "../support/buildingId";
import { caseId } from "../support/caseId";
import { test } from "../support/test";
import { DESKTOP, MOBILE } from "../support/viewports";

const THEMES: Theme[] = ["light", "dark"];

const C8_LAYOUT = {
	mobile: { h: 224 },
	desktop: { h: 284 },
};

const LAYOUTS = [
	["모바일", MOBILE, "mobile"],
	["데스크톱", DESKTOP, "desktop"],
] as const;

const N = C8_ID_LIST.length;

function dealsOf(id: number): ChartDeal[] {
	return C8_DEALS[C8_SET[id] ?? ""] ?? [];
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
				test(`${caseId("C8", 1 + layoutIndex * 2 * N + themeIndex * N + idIndex)} ${name} ${theme} id ${id}의 그래프가 이름에 전세와 매매 건수를 담고 높이가 ${C8_LAYOUT[layout].h}이며 캔버스를 그림`, async ({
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
					await graph.locator("canvas").first().waitFor();
				});
			}
		});
	}
}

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

	test("C8-28 320px에서 id 1, 4의 그래프가 가로 스크롤 없이 들어옴", async ({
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
