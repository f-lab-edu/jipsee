import type { BuildingSearchPage } from "@/entities/building/model/buildingSearchPage";
import type { BuildingSearchResult } from "@/entities/building/model/buildingSearchResult";
import type { ProblemDetailResponse } from "@/shared/api/problemDetailResponse";
import { paths } from "@/shared/routes/paths";

/**
 * 건물 > 검색 결과 조회
 *
 * - 브라우저에서 BFF를 호출해 keyword의 첫 페이지를 조회하고 응답 상태를 결과 종류로 바꿈
 * - 200이면 found, 400이고 코드가 KEYWORD_TOO_SHORT이면 queryTooShort, 429이면 tooManyRequests
 * - 그 밖의 응답과 연결 실패는 failed
 * - 요청이 중단되면 AbortError를 그대로 던짐
 *
 * @param signal 요청 중단 신호
 */
export async function fetchBuildingSearchResult(
	keyword: string,
	signal: AbortSignal,
): Promise<BuildingSearchResult> {
	const query = new URLSearchParams({ keyword, page: "0" });

	try {
		const response = await fetch(`${paths.buildingsSearchApi}?${query}`, {
			signal,
		});

		if (response.status === 429) {
			return { kind: "tooManyRequests" };
		}

		if (response.status === 400) {
			const problem: ProblemDetailResponse = await response.json();

			if (problem.code === "KEYWORD_TOO_SHORT") {
				return { kind: "queryTooShort" };
			}

			return { kind: "failed" };
		}

		if (!response.ok) {
			return { kind: "failed" };
		}

		return {
			kind: "found",
			...((await response.json()) as BuildingSearchPage),
		};
	} catch (error) {
		if (signal.aborted) {
			throw error;
		}

		return { kind: "failed" };
	}
}
