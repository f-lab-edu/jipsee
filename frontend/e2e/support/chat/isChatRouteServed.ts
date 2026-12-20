import type { APIRequestContext } from "@playwright/test";

let served: Promise<boolean> | undefined;

export function isChatRouteServed(
	request: APIRequestContext,
): Promise<boolean> {
	served ??= request
		.get("/chat", { maxRedirects: 0 })
		.then((response) => response.status() !== 404);

	return served;
}
