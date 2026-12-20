import { paths } from "@/shared/routes/paths";

/**
 * 건물 상세 > 현재 주소가 해당 건물 주소인지 확인
 *
 * - 인코딩을 풀어 비교하며 경로가 같으면 true 반환
 */
export function isBuildingPath(buildingId: string): boolean {
	return (
		decodeURIComponent(window.location.pathname) ===
		decodeURIComponent(paths.building(buildingId))
	);
}
