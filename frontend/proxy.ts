import { type NextRequest, NextResponse } from "next/server";
import { toKeyword } from "@/pages/search/lib/toKeyword";
import { paths } from "@/shared/routes/paths";

/**
 * 검색 > 빈 검색어 이동
 *
 * - 검색어가 비면 홈으로 307 이동
 * - loading.tsx가 응답을 먼저 보내면 상태 코드가 200이 되므로 렌더링 전에 이동
 */
export function proxy({ nextUrl }: NextRequest) {
	const values = nextUrl.searchParams.getAll("keyword");

	if (values.length === 1 && toKeyword(values[0]) !== "") {
		return NextResponse.next();
	}

	return NextResponse.redirect(new URL(paths.home, nextUrl));
}

// 링크와 폼의 prefetch는 검색어 없는 /search로 로딩 화면을 받으므로 제외
export const config = {
	matcher: [
		{
			source: "/search",
			missing: [{ type: "header", key: "next-router-prefetch" }],
		},
	],
};
