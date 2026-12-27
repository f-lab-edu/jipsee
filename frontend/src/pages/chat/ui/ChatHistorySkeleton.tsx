"use client";

import { Box, HStack, VStack } from "@seed-design/react";
import { useSession } from "@/entities/session/model/useSession";
import { chatCopy } from "@/pages/chat/config/chatCopy";
import { chatHistoryStyles } from "@/pages/chat/config/chatHistoryStyles";
import { chatScreenStyles } from "@/pages/chat/config/chatScreenStyles";
import ChatHistoryToolbarRow from "@/pages/chat/ui/ChatHistoryToolbarRow";
import { paths } from "@/shared/routes/paths";
import ResultSkeleton from "@/shared/ui/ResultSkeleton";
import Header from "@/widgets/header/ui/Header";
import HeaderBackButton from "@/widgets/header/ui/HeaderBackButton";

/**
 * 집사 > 대화 목록 로딩 화면
 *
 * - 대화 목록 화면과 같은 헤더와 도구줄 아래 목록 자리에 스켈레톤 출력
 */
export default function ChatHistorySkeleton() {
	const session = useSession();
	const style = chatScreenStyles;

	return (
		<>
			<Header
				session={session}
				currentPath={paths.chatHistory}
				mobileBack={<HeaderBackButton />}
			/>
			<VStack as="main" data-area="main" {...style.main}>
				<HStack
					as="section"
					aria-label={chatCopy.historyTitle}
					data-area="chat-card"
					{...style.hiddenOnDesktopCard}
				>
					<VStack {...style.pane}>
						<ChatHistoryToolbarRow />
						<Box {...chatHistoryStyles.notice}>
							<ResultSkeleton />
						</Box>
					</VStack>
				</HStack>
			</VStack>
		</>
	);
}
