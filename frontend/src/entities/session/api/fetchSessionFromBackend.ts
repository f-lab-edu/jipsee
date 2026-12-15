import { cookies, headers } from "next/headers";
import type { Session } from "@/entities/session/model/session";
import type { ApiResponse } from "@/shared/api/apiResponse";
import { getApiUrl } from "@/shared/api/apiUrl";
import { fetchBackend } from "@/shared/api/fetchBackend";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

// 백엔드가 발급하는 세션 쿠키 이름
const SESSION_COOKIE_NAME = "SESSION";

/**
 * 세션 > 백엔드 세션 조회
 *
 * - SESSION 쿠키가 없으면 백엔드를 호출하지 않고 null 반환
 * - 요청의 Cookie를 실어 내 정보를 조회
 * - 200이면 provider를 가진 세션 반환, 401이면 null 반환
 * - 그 밖의 상태, 본문 오류, 호출 실패는 오류 발생
 */
export async function fetchSessionFromBackend(): Promise<Nullable<Session>> {
	const cookieStore = await cookies();

	if (!cookieStore.has(SESSION_COOKIE_NAME)) {
		return null;
	}

	const requestHeaders = await headers();
	const response = await fetchBackend(
		new Request(getApiUrl(), {
			headers: { cookie: requestHeaders.get("cookie") ?? "" },
		}),
		{ method: "GET", path: "/users/me" },
	);

	if (response === null) {
		throw new Error("세션 조회 호출 실패");
	}

	if (response.status === 401) {
		return null;
	}

	if (response.status !== 200) {
		throw new Error(`세션 조회 실패: ${response.status}`);
	}

	const body: ApiResponse<Session> = await response.json();

	return { provider: body.data.provider };
}
