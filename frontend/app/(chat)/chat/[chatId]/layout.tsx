import { redirect } from "next/navigation";
import { getSession } from "@/entities/session/api/getSession";
import { paths } from "@/shared/routes/paths";

/**
 * 집사 > 지난 대화 레이아웃
 *
 * - 로그인하지 않은 상태면 돌아올 경로를 담아 로그인으로 이동
 * - loading.tsx가 응답을 먼저 보내면 상태 코드가 200이 되므로 그 바깥에서 이동
 */
export default async function ChatDetailLayout({
	children,
	params,
}: LayoutProps<"/chat/[chatId]">) {
	const [{ chatId }, session] = await Promise.all([params, getSession()]);

	if (!session) {
		redirect(paths.loginWithNext(`${paths.chat}/${chatId}`));
	}

	return children;
}
