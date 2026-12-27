"use client";

import { useSession } from "@/entities/session/model/useSession";
import BuildingSkeleton from "@/pages/building/ui/BuildingSkeleton";
import ChatSkeleton from "@/pages/chat/ui/ChatSkeleton";
import { toKeyword } from "@/pages/search/lib/toKeyword";
import SearchSkeleton from "@/pages/search/ui/SearchSkeleton";
import { paths } from "@/shared/routes/paths";
import PageColumn from "@/shared/ui/PageColumn";
import BottomNav from "@/widgets/bottomNav/ui/BottomNav";
import Footer from "@/widgets/footer/ui/Footer";
import { isBuildingDetailPath } from "./isBuildingDetailPath";
import { isChatDetailPath } from "./isChatDetailPath";
import { pendingBaseUrl } from "./pendingBaseUrl";

interface PendingScreenProps {
	href: string;
}

/**
 * 화면 전환 > 대기 화면
 *
 * - 이동할 경로의 화면 구성에 맞춘 스켈레톤 출력
 */
export default function PendingScreen({ href }: PendingScreenProps) {
	const session = useSession();
	const url = new URL(href, pendingBaseUrl);

	if (url.pathname === paths.search) {
		return (
			<PageColumn>
				<SearchSkeleton
					keyword={toKeyword(url.searchParams.get("keyword") ?? undefined)}
				/>
				<BottomNav session={session} />
			</PageColumn>
		);
	}

	if (isBuildingDetailPath(url.pathname)) {
		return (
			<PageColumn>
				<BuildingSkeleton currentPath={href} />
				<BottomNav session={session} />
			</PageColumn>
		);
	}

	if (isChatDetailPath(url.pathname)) {
		return (
			<PageColumn>
				<ChatSkeleton currentPath={url.pathname} />
				<Footer />
				<BottomNav session={session} />
			</PageColumn>
		);
	}

	return null;
}
