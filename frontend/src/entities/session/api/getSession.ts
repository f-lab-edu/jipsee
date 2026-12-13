import { connection } from "next/server";
import { cache } from "react";
import { fetchSessionFromBackend } from "@/entities/session/api/fetchSessionFromBackend";
import { readSessionMock } from "@/entities/session/api/readSessionMock";
import type { Session } from "@/entities/session/model/session";
import { hasApiUrl } from "@/shared/api/hasApiUrl";
import { phase2RoutesEnabled } from "@/shared/config/phase2Routes";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

/**
 * 세션 > 현재 세션 조회
 *
 * - phase2RoutesEnabled가 true이면 요청 시점까지 기다려 정적 생성에서 제외
 * - phase2RoutesEnabled가 true이고 API_URL이 있으면 백엔드에서 조회
 * - 그 밖에는 목업 세션 반환
 * - 한 요청 안에서 여러 번 불러도 한 번만 조회하도록 cache로 감쌈
 */
export const getSession = cache(async (): Promise<Nullable<Session>> => {
	if (phase2RoutesEnabled) {
		// API_URL은 실행 환경에만 있어 빌드 시점에 판단하지 않음
		await connection();

		if (hasApiUrl()) {
			return fetchSessionFromBackend();
		}
	}

	return readSessionMock();
});
