/** 운영 빌드(next build) 서버를 대상으로 돌리는 모드(TC_PROD_BUILD=on)일 때만 true */
export function PROD_BUILD_MODE() {
	return process.env.TC_PROD_BUILD === "on";
}

export const PROD_BUILD_SKIP_REASON =
	"운영 빌드에서만 돌림(TC_PROD_BUILD=on). 개발 서버는 prefetch가 없어 응답 전에 loading.tsx가 표시되지 않음";
