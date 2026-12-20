"use client";

import { createContext, useContext } from "react";

type SearchSubmit = (keyword: string) => void;

export const SearchSubmitContext = createContext<SearchSubmit | null>(null);

/**
 * 검색 > 제출 함수 조회
 *
 * - 제자리 조회 컨테이너 안이면 그 컨테이너의 제출 함수 반환
 * - 그 밖에는 null 반환. 검색 폼은 검색 페이지로 이동
 */
export function useSearchSubmit(): SearchSubmit | null {
	return useContext(SearchSubmitContext);
}
