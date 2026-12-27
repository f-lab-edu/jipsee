import { paths } from "@/shared/routes/paths";

/** 화면 전환 > 대기 화면이 있는 경로인지 판단 */
export function hasPendingScreen(href: string): boolean {
	const { pathname } = new URL(href, "http://pending");

	return (
		pathname === paths.search || pathname.startsWith(`${paths.buildings}/`)
	);
}
