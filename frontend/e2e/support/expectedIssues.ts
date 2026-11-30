import type { AllowedIssue } from "./collectConsoleIssues";

/** 없는 주소나 notFound()가 응답한 화면을 여는 테스트가 콘솔 오류 검사에서 제외할 조건. 개발 서버가 404 문서와 Seed 테마 스크립트를 오류로 남김 */
export const NOT_FOUND_PAGE: readonly AllowedIssue[] = [
	{ text: /status of 404/ },
	{ text: /Encountered a script tag while rendering React component/ },
];

/** 서버 오류를 일부러 던진 화면을 여는 테스트가 제외할 조건. 개발 서버가 오류 경계의 오류와 빠진 아이콘 링크의 favicon 요청을 오류로 남김 */
export const ERROR_BOUNDARY_PAGE: readonly AllowedIssue[] = [
	{ text: /호출 실패 목업/ },
	{ text: /status of 500/, url: /\/buildings\// },
	{ text: /Encountered a script tag while rendering React component/ },
	{ text: /Failed to load resource/, url: /\/favicon\.ico$/ },
];

/** 검색 더 보기 BFF 요청을 일부러 실패시키는 테스트가 제외할 조건 */
export const SEARCH_MORE_FAILURE: readonly AllowedIssue[] = [
	{ text: /Failed to load resource/, url: /\/api\/buildings\/search/ },
];

/** 주변 거래 BFF 요청을 일부러 실패시키는 테스트가 제외할 조건 */
export const NEARBY_DEALS_FAILURE: readonly AllowedIssue[] = [
	{ text: /Failed to load resource/, url: /\/nearby-deals/ },
];
