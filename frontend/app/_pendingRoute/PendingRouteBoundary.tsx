"use client";

import { Box } from "@seed-design/react";
import { useRouter } from "next/navigation";
import { type ReactNode, useCallback, useState, useTransition } from "react";
import { PendingCancelContext } from "@/shared/lib/pendingRoute/pendingCancelContext";
import { PendingRouteContext } from "@/shared/lib/pendingRoute/pendingRouteContext";
import { cancelPendingNavigation } from "./cancelPendingNavigation";
import { hasPendingScreen } from "./hasPendingScreen";
import PendingScreen from "./PendingScreen";
import { pendingRouteStyles } from "./pendingRouteStyles";

interface PendingRouteBoundaryProps {
	children: ReactNode;
}

/**
 * 화면 전환 > 대기 화면 영역
 *
 * - 서버 응답을 기다리는 동안 이전 화면 위에 이동할 화면의 스켈레톤 출력
 * - 뒤로 가기의 스크롤 위치 유지를 위해 이전 화면은 마운트 상태로 유지하고 조작만 차단
 * - 직접 접속은 대상에서 제외
 * - 대기 화면의 뒤로 가기는 이동을 취소하고 출발 화면 유지
 */
export default function PendingRouteBoundary({
	children,
}: PendingRouteBoundaryProps) {
	const router = useRouter();
	const [href, setHref] = useState("");
	const [isPending, startTransition] = useTransition();

	const navigate = useCallback(
		(next: string) => {
			if (!hasPendingScreen(next)) {
				return false;
			}

			setHref(next);
			startTransition(() => router.push(next));

			return true;
		},
		[router],
	);

	return (
		<PendingRouteContext.Provider value={navigate}>
			<div inert={isPending} style={{ display: "contents" }}>
				{children}
			</div>
			{isPending && (
				<Box data-testid="route-pending" {...pendingRouteStyles.overlay}>
					<PendingCancelContext.Provider value={cancelPendingNavigation}>
						<PendingScreen href={href} />
					</PendingCancelContext.Provider>
				</Box>
			)}
		</PendingRouteContext.Provider>
	);
}
