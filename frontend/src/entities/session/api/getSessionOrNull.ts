import { unstable_rethrow } from "next/navigation";
import { getSession } from "@/entities/session/api/getSession";
import type { Session } from "@/entities/session/model/session";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

/**
 * 세션 > 오류를 로그아웃으로 보는 세션 조회
 *
 * - 조회에 실패하면 null 반환
 * - Next.js가 동적 렌더링 판정에 쓰는 내부 오류는 다시 던짐
 */
export async function getSessionOrNull(): Promise<Nullable<Session>> {
	try {
		return await getSession();
	} catch (error) {
		unstable_rethrow(error);
		return null;
	}
}
