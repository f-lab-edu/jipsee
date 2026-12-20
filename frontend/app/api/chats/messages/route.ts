import { postChatMessage } from "@/entities/chat/api/postChatMessage";
import { getSession } from "@/entities/session/api/getSession";
import { rejectForeignOrigin } from "@/shared/api/rejectForeignOrigin";
import { phase2RoutesEnabled } from "@/shared/config/phase2Routes";
import { isChatRoutesEnabled } from "@/shared/lib/chatRoutes/isChatRoutesEnabled";

export const dynamic = "force-dynamic";

/**
 * API > 집사 질문 전송
 *
 * - phase2RoutesEnabled가 false이거나, chatRoutesEnabled가 false이고 개발 환경의 덮어쓰기 환경 변수(CHAT_ROUTES_FORCE_ENABLED)가 true가 아니면 404 반환
 * - 요청의 Origin이 SITE_URL의 출처와 다르거나 없으면 403 반환
 * - 로그인하지 않았으면 401 반환
 */
export async function POST(request: Request) {
	if (!phase2RoutesEnabled || !isChatRoutesEnabled()) {
		return new Response(null, { status: 404 });
	}

	const rejection = rejectForeignOrigin(request);
	if (rejection) {
		return rejection;
	}

	const session = await getSession();

	if (!session) {
		return new Response(null, { status: 401 });
	}

	return postChatMessage(request);
}
