import type { Locator, Page } from "@playwright/test";
import { readPixel } from "../readPixel";

export type Rect = {
	x: number;
	y: number;
	w: number;
	h: number;
	r: number;
	b: number;
};

type TextStyle = {
	fs: string;
	fw: string;
	lh: string;
	color: string;
};

type H1Info = TextStyle & {
	text: string;
	rect: Rect;
	inHeader: boolean;
	inMain: boolean;
};

export type BuildingMeasure = {
	vw: number;
	vh: number;
	scrollW: number;
	scrollH: number;
	title: string;
	bodyText: string;
	bodyBg: string;
	dupIds: string[];
	mainCount: number;
	headerCount: number;
	footerCount: number;
	logoVisible: number;
	loginVisible: number;
	myInfoVisible: number;
	h1s: H1Info[];
	backs: { rect: Rect; bg: string; radius: string; tabIndex: number }[];
	header?: Rect;
	headerText?: string;
	headerBorder?: { w: number; color: string } | null;
	footer?: Rect;
	main?: Rect;
	column?: Rect;
	bgHeader?: string;
	bgMain?: string;
	bgCard?: string;
	bgFooter?: string;
	bgOutside?: string | null;
	h1TextRight?: number;
	baselineH1?: number;
	addr?: TextStyle & {
		text: string;
		rect: Rect;
		textLeft: number;
	};
	baselineAddr?: number;
};

export type MeasureOptions = {
	/** 데스크톱 제목 줄의 주소 부제. 건물명이 있는 건물에서 화면에 보이는 주소 글자를 넘김 */
	address?: string;
};

export async function rectOf(locator: Locator): Promise<Rect> {
	const box = await locator.first().boundingBox();
	if (!box) throw new Error("요소가 화면에 없음");
	return {
		x: box.x,
		y: box.y,
		w: box.width,
		h: box.height,
		r: box.x + box.width,
		b: box.y + box.height,
	};
}

async function styleOf<Key extends string>(
	locator: Locator,
	names: readonly Key[],
) {
	return locator
		.first()
		.evaluate(
			(element, props) =>
				Object.fromEntries(
					props.map((name) => [
						name,
						getComputedStyle(element).getPropertyValue(name),
					]),
				),
			names,
		) as Promise<Record<Key, string>>;
}

async function textStyleOf(locator: Locator): Promise<TextStyle> {
	const style = await styleOf(locator, [
		"font-size",
		"font-weight",
		"line-height",
		"color",
	]);
	return {
		fs: style["font-size"],
		fw: style["font-weight"],
		lh: style["line-height"],
		color: style.color,
	};
}

/** 글자가 놓인 오른쪽 끝(글자 상자 기준)과 기준선 아래 끝을 읽음 */
export async function readTextMetrics(locator: Locator) {
	return locator.first().evaluate((element) => {
		const range = document.createRange();
		range.selectNodeContents(element);
		const rect = range.getBoundingClientRect();
		const probe = document.createElement("span");
		probe.style.cssText =
			"display:inline-block;width:0;height:0;vertical-align:baseline";
		element.appendChild(probe);
		const baseline = probe.getBoundingClientRect().bottom;
		probe.remove();
		return { left: rect.left, right: rect.right, baseline };
	});
}

/** 건물 상세 화면의 헤더, 제목, 열, 배경을 읽음. 요소는 역할, 이름, 글자로 찾고 배경색은 화면 점의 색을 읽음 */
export async function measure(
	page: Page,
	{ address }: MeasureOptions = {},
): Promise<BuildingMeasure> {
	const banner = page.getByRole("banner");
	const main = page.getByRole("main");
	const footer = page.getByRole("contentinfo");
	const heading = page.getByRole("heading", { level: 1 });

	const doc = await page.evaluate(() => {
		const ids = [...document.querySelectorAll("[id]")].map((e) => e.id);
		return {
			vw: document.documentElement.clientWidth,
			vh: window.innerHeight,
			scrollW: document.documentElement.scrollWidth,
			scrollH: document.documentElement.scrollHeight,
			bodyText: document.body.innerText,
			dupIds: [...new Set(ids.filter((id, i) => ids.indexOf(id) !== i))],
		};
	});

	const out: BuildingMeasure = {
		...doc,
		title: await page.title(),
		bodyBg: (await styleOf(page.locator("body"), ["background-color"]))[
			"background-color"
		],
		mainCount: await main.count(),
		headerCount: await banner.count(),
		footerCount: await footer.count(),
		logoVisible: await page.getByRole("link", { name: "집씨 홈" }).count(),
		loginVisible:
			(await banner
				.getByRole("link", { name: "로그인", exact: true })
				.count()) +
			(await banner
				.getByRole("button", { name: "로그인", exact: true })
				.count()),
		myInfoVisible:
			(await banner
				.getByRole("link", { name: "내 정보", exact: true })
				.count()) +
			(await banner
				.getByRole("button", { name: "내 정보", exact: true })
				.count()),
		h1s: [],
		backs: [],
	};

	for (const h1 of await heading.all()) {
		const text = ((await h1.textContent()) ?? "").trim();
		out.h1s.push({
			text,
			rect: await rectOf(h1),
			...(await textStyleOf(h1)),
			inHeader:
				(await banner.getByRole("heading", { level: 1, name: text }).count()) >
				0,
			inMain:
				(await main.getByRole("heading", { level: 1, name: text }).count()) > 0,
		});
	}

	for (const back of await page
		.getByRole("button", { name: "뒤로 가기" })
		.all()) {
		const style = await styleOf(back, ["background-color", "border-radius"]);
		out.backs.push({
			rect: await rectOf(back),
			bg: style["background-color"],
			radius: style["border-radius"],
			tabIndex: await back.evaluate(
				(element) => (element as HTMLElement).tabIndex,
			),
		});
	}

	if (out.headerCount > 0) {
		out.header = await rectOf(banner);
		out.headerText = ((await banner.innerText()) ?? "").trim();
		// 헤더 아래 테두리는 헤더 맨 아래 한 줄에 보이는 색과 그 위 줄의 색이 다르면 있는 것으로 봄
		const probeX = out.header.r - 8;
		const lastLine = await readPixel(page, probeX, out.header.b - 1);
		const above = await readPixel(page, probeX, out.header.b - 3);
		out.headerBorder = lastLine === above ? null : { w: 1, color: lastLine };
	}
	if (out.footerCount > 0) out.footer = await rectOf(footer);
	if (out.mainCount > 0) out.main = await rectOf(main);

	// 열은 헤더와 푸터, 본문이 모두 같은 폭으로 놓이는 흰 세로 열이라 헤더의 가로 위치와 폭을 씀
	if (out.header && out.main && out.footer) {
		out.column = { ...out.header, y: out.main.y, h: out.main.h, b: out.main.b };
		const probeX = Math.min(out.column.r - 8, doc.vw - 1);
		out.bgHeader = await readPixel(
			page,
			probeX,
			out.header.y + out.header.h / 2,
		);
		out.bgMain = await readPixel(page, probeX, out.main.y + 60);
		out.bgCard = await readPixel(page, out.main.x + 2, out.main.y + 60);
		out.bgFooter = await readFooterBackground(page);
		out.bgOutside =
			out.column.x > 12 ? await readPixel(page, 5, out.main.y + 60) : null;
	}

	if (address !== undefined) {
		const h1 = heading.filter({ visible: true }).first();
		const addr = main.getByText(address, { exact: true }).first();
		if ((await addr.count()) > 0 && (await addr.isVisible())) {
			const h1Metrics = await readTextMetrics(h1);
			const addrMetrics = await readTextMetrics(addr);
			out.addr = {
				text: ((await addr.textContent()) ?? "").trim(),
				rect: await rectOf(addr),
				...(await textStyleOf(addr)),
				textLeft: addrMetrics.left,
			};
			out.h1TextRight = h1Metrics.right;
			out.baselineH1 = h1Metrics.baseline;
			out.baselineAddr = addrMetrics.baseline;
		}
	}
	return out;
}

/** 푸터에 실제로 보이는 배경색. 푸터가 화면 밖이면 화면에 들어오도록 스크롤했다가 되돌림 */
export async function readFooterBackground(page: Page) {
	const footer = page.getByRole("contentinfo");
	await footer.scrollIntoViewIfNeeded();
	const rect = await rectOf(footer);
	const viewportWidth = await page.evaluate(
		() => document.documentElement.clientWidth,
	);
	const color = await readPixel(
		page,
		Math.min(rect.r - 8, viewportWidth - 1),
		rect.y + rect.h / 2,
	);
	await page.evaluate(() => window.scrollTo(0, 0));
	return color;
}
