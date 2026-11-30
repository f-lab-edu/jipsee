import { inflateSync } from "node:zlib";
import type { Page } from "@playwright/test";

/** PNG 한 줄(필터 바이트 포함)을 필터 없는 바이트로 되돌림. 화면 조각이 한 줄이라 윗줄은 0임 */
function unfilterRow(row: Buffer, bytesPerPixel: number) {
	const filter = row[0];
	const data = Buffer.from(row.subarray(1));
	for (let i = 0; i < data.length; i++) {
		const left = i >= bytesPerPixel ? data[i - bytesPerPixel] : 0;
		if (filter === 1) data[i] = (data[i] + left) & 255;
		else if (filter === 3) data[i] = (data[i] + (left >> 1)) & 255;
		else if (filter === 4) data[i] = (data[i] + left) & 255;
	}
	return data;
}

/** 화면의 한 점에 실제로 보이는 색을 rgb(r, g, b)로 읽음. 점은 현재 뷰포트 안이어야 함 */
export async function readPixel(page: Page, x: number, y: number) {
	const png = await page.screenshot({
		clip: { x: Math.floor(x), y: Math.floor(y), width: 1, height: 1 },
	});
	const colorType = png[25];
	const bytesPerPixel = colorType === 6 ? 4 : 3;
	const chunks: Buffer[] = [];
	let offset = 8;
	while (offset < png.length) {
		const length = png.readUInt32BE(offset);
		const type = png.toString("ascii", offset + 4, offset + 8);
		if (type === "IDAT") {
			chunks.push(png.subarray(offset + 8, offset + 8 + length));
		}
		offset += 12 + length;
	}
	const pixel = unfilterRow(inflateSync(Buffer.concat(chunks)), bytesPerPixel);
	return `rgb(${pixel[0]}, ${pixel[1]}, ${pixel[2]})`;
}
