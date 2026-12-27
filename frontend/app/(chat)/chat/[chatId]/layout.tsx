import { notFound, redirect } from "next/navigation";
import { getChat } from "@/entities/chat/api/getChat";
import { getSession } from "@/entities/session/api/getSession";
import { toPositiveId } from "@/shared/lib/ids/toPositiveId";
import { paths } from "@/shared/routes/paths";

/**
 * 집사 > 지난 대화 레이아웃
 *
 * - 로그인하지 않은 상태면 돌아올 경로를 담아 로그인으로 이동
 * - 번호가 양의 정수가 아니거나 없는 대화이면 404
 * - loading.tsx가 응답을 먼저 보내면 상태 코드가 200이 되므로 이동과 404 판정을 그 바깥에서 실행
 */
export default async function ChatDetailLayout({
	children,
	params,
}: LayoutProps<"/chat/[chatId]">) {
	const [{ chatId }, session] = await Promise.all([params, getSession()]);

	if (!session) {
		redirect(paths.loginWithNext(`${paths.chat}/${chatId}`));
	}

	const id = toPositiveId(chatId);

	if (id === null || (await getChat(id)) === null) {
		notFound();
	}

	return children;
}
