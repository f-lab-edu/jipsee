import type { Page } from "@playwright/test";
import { rectOf } from "../buildingDetail/measure";
import { readStyle } from "../policy/readStyle";
import { readPixel } from "../readPixel";

/** 흰 세로 열의 배경, 폭, 위치와 main의 배경, 테두리를 읽음. 열은 헤더의 가로 위치와 폭을 쓰고 배경은 화면 점의 색을 읽음 */
export async function readColumn(page: Page) {
	const main = page.getByRole("main");
	const header = await rectOf(page.getByRole("banner"));
	const mainBox = await rectOf(main);
	const mainStyle = await readStyle(main, [
		"border-top-width",
		"border-top-left-radius",
		"margin-left",
		"margin-right",
	]);
	const viewportWidth = page.viewportSize()?.width ?? 0;
	return {
		columnBackground: await readPixel(page, header.r - 8, mainBox.y + 60),
		bodyBackground: (
			await readStyle(page.locator("body"), ["background-color"])
		)["background-color"],
		headerBackground: await readPixel(
			page,
			header.r - 8,
			header.y + header.h / 2,
		),
		columnX: header.x,
		columnWidth: header.w,
		mainWidth: mainBox.w,
		mainBorderTopWidth: mainStyle["border-top-width"],
		mainBorderRadius: mainStyle["border-top-left-radius"],
		mainMarginLeft: mainStyle["margin-left"],
		mainMarginRight: mainStyle["margin-right"],
		viewportWidth,
	};
}
