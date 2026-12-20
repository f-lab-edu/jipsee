import type { Metadata } from "next";
import { getSessionOrNull } from "@/entities/session/api/getSessionOrNull";
import StatusScreen from "@/pages/status/ui/StatusScreen";
import { statusCopy } from "@/shared/config/statusCopy";

export const metadata: Metadata = {
	title: statusCopy.tooManyRequests.titleLines.join(" "),
};

/**
 * 429 > 페이지
 *
 * - 요청 제한을 넘긴 요청에 헤더, 푸터, 하단 내비게이션을 둔 429 화면 출력
 */
export default async function TooManyRequests() {
	const session = await getSessionOrNull();

	return <StatusScreen kind="tooManyRequests" session={session} />;
}
