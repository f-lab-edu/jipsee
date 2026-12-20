import { type APIRequestContext, test } from "@playwright/test";
import { isChatRouteServed } from "./isChatRouteServed";

export async function skipUnlessChatRouteServed(request: APIRequestContext) {
	test.skip(
		!(await isChatRouteServed(request)),
		"서버가 챗봇 경로를 404로 응답함(서버의 chatRoutesEnabled와 CHAT_ROUTES_FORCE_ENABLED 확인)",
	);
}
