import { paths } from "@/shared/routes/paths";
import { isBuildingDetailPath } from "./isBuildingDetailPath";
import { isChatDetailPath } from "./isChatDetailPath";
import { pendingBaseUrl } from "./pendingBaseUrl";

/** 화면 전환 > 대기 화면이 있는 경로인지 판단 */
export function hasPendingScreen(href: string): boolean {
	const { pathname } = new URL(href, pendingBaseUrl);

	return (
		pathname === paths.search ||
		isBuildingDetailPath(pathname) ||
		isChatDetailPath(pathname)
	);
}
