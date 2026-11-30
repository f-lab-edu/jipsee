import type { BrowserContext } from "@playwright/test";

export type BuildingFailure =
	| "none"
	| "searchFailed"
	| "searchRateLimited"
	| "buildingFailed"
	| "buildingRateLimited";

/** 이 브라우저 컨텍스트의 요청에 목업이 만들 검색과 건물 상세 실패를 정함. 백엔드 주소가 없을 때만 목업이 응답함 */
export async function setBuildingFailure(
	context: BrowserContext,
	failure: BuildingFailure,
) {
	await context.addCookies([
		{
			name: "jipsee-mock-building",
			value: failure,
			domain: "localhost",
			path: "/",
		},
	]);
}
