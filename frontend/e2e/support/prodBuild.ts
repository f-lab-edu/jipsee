/** 운영 빌드(next build) 서버를 대상으로 돌리는 모드(TC_PROD_BUILD=on)일 때만 true */
export const PROD_BUILD_MODE = process.env.TC_PROD_BUILD === "on";

export const PROD_BUILD_SKIP_REASON =
	"운영 빌드에서만 돌림(next build 뒤 API_URL을 가짜 백엔드 주소로 정한 next start를 3000에 띄우고 TC_PROD_BUILD=on). 개발 서버는 prefetch가 없어 응답 전에 loading.tsx가 표시되지 않음";
