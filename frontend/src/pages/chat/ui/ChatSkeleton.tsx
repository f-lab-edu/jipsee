"use client";

import { Box, HStack, VStack } from "@seed-design/react";
import { usePathname } from "next/navigation";
import { useSession } from "@/entities/session/model/useSession";
import { chatCopy } from "@/pages/chat/config/chatCopy";
import { chatRailStyles } from "@/pages/chat/config/chatRailStyles";
import { chatScreenStyles } from "@/pages/chat/config/chatScreenStyles";
import ChatNewChatProvider from "@/pages/chat/ui/ChatNewChatProvider";
import ChatToolbar from "@/pages/chat/ui/ChatToolbar";
import ResultSkeleton from "@/shared/ui/ResultSkeleton";
import Header from "@/widgets/header/ui/Header";
import HeaderBackButton from "@/widgets/header/ui/HeaderBackButton";

/**
 * 채팅 > 로딩 화면
 *
 * - 채팅 화면과 같은 헤더와 도구줄 출력
 * - 대화 자리와 1280 이상의 대화 목록 레일 자리에 스켈레톤 출력
 */
export default function ChatSkeleton() {
	const session = useSession();
	const currentPath = usePathname() ?? "";
	const style = chatScreenStyles;

	return (
		<>
			<Header
				session={session}
				currentPath={currentPath}
				mobileBack={<HeaderBackButton />}
			/>
			<VStack as="main" data-area="main" {...style.main}>
				<ChatNewChatProvider>
					<HStack
						as="section"
						aria-label={chatCopy.title}
						data-area="chat-card"
						{...style.card}
					>
						<VStack {...chatRailStyles.root}>
							<Box {...chatRailStyles.notice}>
								<ResultSkeleton />
							</Box>
						</VStack>
						<VStack data-area="chat-pane" {...style.pane}>
							<ChatToolbar />
							<Box {...style.chipWrapper}>
								<ResultSkeleton />
							</Box>
						</VStack>
					</HStack>
				</ChatNewChatProvider>
			</VStack>
		</>
	);
}
