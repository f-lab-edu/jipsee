import { paths } from "@/shared/routes/paths";

/** 화면 전환 > 건물 상세 경로인지 판단 */
export function isBuildingDetailPath(pathname: string): boolean {
	return pathname.startsWith(`${paths.buildings}/`);
}
