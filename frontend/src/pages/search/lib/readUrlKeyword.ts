import { toKeyword } from "@/pages/search/lib/toKeyword";

/**
 * 검색 > 현재 주소의 검색어 읽기
 *
 * - 브라우저 주소의 keyword 쿼리를 정리해 반환
 */
export function readUrlKeyword(): string {
	return toKeyword(
		new URLSearchParams(window.location.search).get("keyword") ?? undefined,
	);
}
