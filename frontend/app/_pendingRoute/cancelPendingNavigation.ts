/**
 * 화면 전환 > 대기 중인 이동 취소
 *
 * - 현재 주소를 다시 기록하면 Next 라우터가 진행 중인 이동을 버리고 출발 화면을 유지
 */
export function cancelPendingNavigation() {
	window.history.replaceState(null, "", window.location.href);
}
