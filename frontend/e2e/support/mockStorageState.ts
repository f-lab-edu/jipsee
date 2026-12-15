// 앱의 목업 쿠키를 TC_SESSION, TC_CHAT에서 만들어 모든 TC의 브라우저에 미리 넣음
// 앱의 소스와 .env.local의 MOCK_SESSION, MOCK_CHAT은 고치지 않아도 됨. 쿠키가 환경 변수보다 앞섬
// TC_SESSION=in이면 GOOGLE로 로그인하고 없으면 none으로 로그아웃함
// TC_CHAT은 normal, dailyLimit, serverError, rateLimit, noHistory 중 하나이고 기본은 normal임
// TC_BUILDING_FAILURE는 none, searchFailed, buildingFailed 중 하나이고 기본은 none임
const session = process.env.TC_SESSION === "in" ? "GOOGLE" : "none";
const chat = process.env.TC_CHAT ?? "normal";
const buildingFailure = process.env.TC_BUILDING_FAILURE ?? "none";
// 2단계를 켜고 API_URL이 있으면 SESSION 쿠키가 있어야 앱이 백엔드(가짜 백엔드)에 세션 조회
const sessionCookieNames = session === "GOOGLE" ? ["SESSION"] : [];

function createCookie(name: string, value: string) {
	return {
		name,
		value,
		domain: "localhost",
		path: "/",
		expires: -1,
		httpOnly: false,
		secure: false,
		sameSite: "Lax" as const,
	};
}

export const mockStorageState = {
	cookies: [
		createCookie("jipsee-mock-session", session),
		createCookie("jipsee-mock-chat", chat),
		createCookie("jipsee-mock-building", buildingFailure),
		...sessionCookieNames.map((name) => createCookie(name, "e2e-session")),
	],
	origins: [],
};
