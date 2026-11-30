import type { Page } from "@playwright/test";
import { LINKS } from "./c5Links";
import { type Rect, rectOf } from "./measure";

export type LinkMeasure = {
	text: string;
	href: string | null;
	target: string | null;
	rel: string | null;
	rect: Rect;
	bg: string;
	radius: string;
	pl: string;
	pr: string;
	bw: string;
	label: { fs: string; fw: string; color: string; left: number } | null;
	svg: (Rect & { color: string }) | null;
};

export type LinksMeasure = {
	found: boolean;
	allAnchors: number;
	links: LinkMeasure[];
};

/** 보이는 외부 링크(공시가격알리미, 안심전세 앱)를 이름으로 찾아 측정함 */
export async function c5MeasureLinks(page: Page): Promise<LinksMeasure> {
	const out: LinksMeasure = { found: false, allAnchors: 0, links: [] };
	for (const { text } of LINKS) {
		out.allAnchors += await page
			.getByRole("link", { name: text, exact: true })
			.count();
	}
	out.found = out.allAnchors > 0;
	for (const { text } of LINKS) {
		const link = page.getByRole("link", { name: text, exact: true }).first();
		if ((await link.count()) === 0) continue;
		const style = await link.evaluate((element) => {
			const css = getComputedStyle(element);
			return {
				bg: css.backgroundColor,
				radius: css.borderTopLeftRadius,
				pl: css.paddingLeft,
				pr: css.paddingRight,
				bw: css.borderTopWidth,
			};
		});
		const label = link.getByText(text, { exact: true });
		const labelInfo = await label.evaluate((element) => {
			const css = getComputedStyle(element);
			const range = document.createRange();
			range.selectNodeContents(element);
			return {
				fs: css.fontSize,
				fw: css.fontWeight,
				color: css.color,
				left: range.getBoundingClientRect().left,
			};
		});
		// 링크 오른쪽의 장식 아이콘은 접근성 트리에 없어 링크 안의 svg로 찾음
		const icon = link.locator("svg");
		const svgColor = await icon.evaluate(
			(element) => getComputedStyle(element).color,
		);
		out.links.push({
			text,
			href: await link.getAttribute("href"),
			target: await link.getAttribute("target"),
			rel: await link.getAttribute("rel"),
			rect: await rectOf(link),
			...style,
			label: labelInfo,
			svg: { ...(await rectOf(icon)), color: svgColor },
		});
	}
	return out;
}
