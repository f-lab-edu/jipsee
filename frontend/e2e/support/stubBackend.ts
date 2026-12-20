import { createServer, type Server } from "node:http";
import type { BrowserContext } from "@playwright/test";

/**
 * 세션 조회와 로그아웃, 탈퇴 BFF 경로(`relayToBackend`)가 부르는 백엔드를 대신하는 가짜 서버
 *
 * - 앱은 서버에서 API_URL을 부르므로 `page.route`로 가로챌 수 없음. 그래서 실제 서버를 하나 띄움
 * - 응답은 브라우저 쿠키 `jipsee-stub-backend`의 값으로 정함. 앱이 요청의 Cookie를 그대로 실어 보내므로 TC마다 다른 응답을 받을 수 있음
 * - 쿠키가 없으면 서버 오류(500)임. 백엔드가 없을 때와 같은 실패로 처리됨
 * - 세션 조회(GET /users/me)는 로그아웃, 탈퇴 실패 TC에서도 로그인이 유지되도록 쿠키 `jipsee-stub-session`으로 따로 정하며 쿠키가 없으면 200
 * - 포트는 API_URL(기본 http://localhost:8080)을 따름. 개발 서버의 `.env.local`과 같은 값이어야 함
 */
export const STUB_COOKIE = "jipsee-stub-backend";
export const STUB_SESSION_COOKIE = "jipsee-stub-session";
export type StubMode = "ok" | "unauthorized" | "serverError";

/** 건물 조회 BFF가 부르는 GET 경로의 응답 방식. 서버가 쿠키 없이 부르므로 건물 id마다 setStubBuildingMode로 정하고 정하지 않은 id는 ok이며 API_URL이 이 서버를 가리키는 개발 서버에서만 쓰임 */
export type StubBuildingMode = "ok" | "nearbyFailed";

const buildingModes = new Map<string, StubBuildingMode>();

const STUB_BUILDING = {
	id: "stub-1",
	name: "스텁빌라",
	address: "마포구 망원동 1-1",
	deals: [
		{
			id: "jeonse-1",
			month: { year: 2026, month: 8 },
			type: "jeonse",
			contract: "new",
			exclusiveArea: 40,
			amount: 20000,
			monthlyRent: null,
			cancelled: false,
		},
	],
};
const STUB_NEARBY = {
	deals: [
		{
			id: 1,
			type: "jeonse",
			buildingName: "스텁이웃빌라",
			month: { year: 2026, month: 8 },
			contract: "new",
			exclusiveArea: 42,
			amount: 21000,
			monthlyRent: null,
		},
	],
	hasNext: false,
	totalCount: 1,
};

const DELETED_SESSION = "JSESSIONID=; Max-Age=0; Path=/";

export function readStubPort() {
	const apiUrl = process.env.API_URL ?? "http://localhost:8080";
	return Number(new URL(apiUrl).port || 80);
}

function readMode(
	cookieHeader: string | undefined,
	cookieName: string,
): StubMode | null {
	const match = cookieHeader?.match(
		new RegExp(`(?:^|;\\s*)${cookieName}=([^;]+)`),
	);
	const value = match?.[1];
	return value === "ok" || value === "unauthorized" || value === "serverError"
		? value
		: null;
}

/** 포트가 이미 쓰이고 있으면 null을 반환함 */
export async function startStubBackend(): Promise<Server | null> {
	const server = createServer((request, response) => {
		if (
			request.url?.startsWith("/__stub/buildings/") &&
			request.method === "PUT"
		) {
			const id = decodeURIComponent(request.url.split("/").pop() ?? "");
			let body = "";
			request.on("data", (chunk) => {
				body += chunk;
			});
			request.on("end", () => {
				buildingModes.set(id, JSON.parse(body).mode as StubBuildingMode);
				response.writeHead(204).end();
			});
			return;
		}
		if (request.method === "GET" && request.url) {
			const path = new URL(request.url, "http://stub").pathname;
			const json = (status: number, body: unknown) =>
				response
					.writeHead(status, { "content-type": "application/json" })
					.end(JSON.stringify(body));
			const idOf = (match: RegExpMatchArray | null) =>
				decodeURIComponent(match?.[1] ?? "");
			if (path === "/users/me") {
				const mode = readMode(request.headers.cookie, STUB_SESSION_COOKIE);
				if (mode === "unauthorized") json(401, { code: "UNAUTHENTICATED" });
				else if (mode === "serverError") json(500, { code: "INTERNAL_ERROR" });
				else json(200, { data: { provider: "GOOGLE" } });
				return;
			}
			if (path === "/data-sources") {
				json(200, {
					data: [
						{ source: "RENT_DEAL", baseMonth: { year: 2026, month: 9 } },
						{ source: "SALE_DEAL", baseMonth: { year: 2026, month: 9 } },
						{ source: "LAW", baseMonth: { year: 2026, month: 9 } },
					],
				});
				return;
			}
			const nearby = path.match(/^\/buildings\/([^/]+)\/nearby-deals$/);
			if (nearby) {
				const mode = buildingModes.get(idOf(nearby));
				if (mode === "nearbyFailed") json(500, { code: "INTERNAL_ERROR" });
				else json(200, { data: STUB_NEARBY });
				return;
			}
			const detail = path.match(/^\/buildings\/([^/]+)$/);
			if (detail) {
				json(200, { data: { ...STUB_BUILDING, id: idOf(detail) } });
				return;
			}
		}
		const mode = readMode(request.headers.cookie, STUB_COOKIE);
		const isLogout = request.method === "POST" && request.url === "/logout";
		const isWithdraw =
			request.method === "DELETE" && request.url === "/users/me";
		if (!isLogout && !isWithdraw) {
			response.writeHead(404).end();
			return;
		}
		if (mode === "ok") {
			// 로그아웃과 탈퇴 모두 204로 세션 쿠키를 지움
			response.writeHead(204, { "set-cookie": DELETED_SESSION }).end();
			return;
		}
		response.writeHead(mode === "unauthorized" ? 401 : 500).end();
	});

	return new Promise((resolve) => {
		server.once("error", () => resolve(null));
		server.listen(readStubPort(), () => resolve(server));
	});
}

export const STUB_DELETED_SESSION = DELETED_SESSION;

/** 가짜 백엔드가 떠 있는지. globalSetup이 정한 값을 TC가 실행될 때 읽어야 하므로 함수로 둠 */
export function STUB_ON() {
	return process.env.TC_STUB_BACKEND === "on";
}

export const STUB_SKIP_REASON =
	"가짜 백엔드를 띄우지 못했음(API_URL 포트 사용 중)";

/** 이 브라우저 컨텍스트의 요청에 가짜 백엔드가 줄 응답을 정함 */
export async function setStubMode(context: BrowserContext, mode: StubMode) {
	await context.addCookies([
		{ name: STUB_COOKIE, value: mode, domain: "localhost", path: "/" },
	]);
}

/** 이 건물 id의 조회에 가짜 백엔드가 줄 응답 방식을 정함 */
export async function setStubBuildingMode(id: string, mode: StubBuildingMode) {
	const response = await fetch(
		`http://localhost:${readStubPort()}/__stub/buildings/${encodeURIComponent(id)}`,
		{
			method: "PUT",
			headers: { "content-type": "application/json" },
			body: JSON.stringify({ mode }),
		},
	);
	if (!response.ok)
		throw new Error(`가짜 백엔드 설정 실패: ${response.status}`);
}

/** 개발 서버의 API_URL이 가짜 백엔드를 가리키는 모드(TC_API_STUB=on)로 돌릴 때만 true */
export function API_STUB_MODE() {
	return process.env.TC_API_STUB === "on";
}

export const API_STUB_SKIP_REASON =
	"개발 서버의 API_URL이 가짜 백엔드를 가리킬 때만 돌림(TC_API_STUB=on). 목업 모드에서는 서버가 백엔드를 부르지 않음";
