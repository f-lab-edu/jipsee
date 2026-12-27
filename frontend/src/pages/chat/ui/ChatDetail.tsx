import type { Chat } from "@/entities/chat/model/chat";
import type { ChatSummary } from "@/entities/chat/model/chatSummary";
import type { Session } from "@/entities/session/model/session";
import ChatPage from "@/pages/chat/ui/ChatPage";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";
import type { FormErrorCode } from "@/shared/model/formErrorCode";
import { paths } from "@/shared/routes/paths";

interface ChatDetailProps {
	session: Session;
	chat: Chat;
	request: Promise<[{ dailyLimitReached: boolean }, ChatSummary[]]>;
	formError: Nullable<FormErrorCode>;
}

/**
 * 채팅 > 지난 대화
 *
 * - 한도 소진 여부와 대화 목록 조회를 기다려 채팅 화면 출력
 */
export default async function ChatDetail({
	session,
	chat,
	request,
	formError,
}: ChatDetailProps) {
	const [{ dailyLimitReached }, chats] = await request;

	return (
		<ChatPage
			session={session}
			currentPath={paths.chatDetail(chat.id)}
			chatId={chat.id}
			buildingId={chat.buildingId}
			buildingName={chat.buildingName}
			initialMessages={chat.messages}
			isLimitReached={dailyLimitReached}
			chats={chats}
			now={new Date()}
			formError={formError}
		/>
	);
}
