"use client";

import { Box, type BoxProps } from "@seed-design/react";
import { useRouter } from "next/navigation";
import type { ReactNode } from "react";
import { backButtonCopy } from "@/shared/config/backButtonCopy";
import { usePendingCancel } from "@/shared/lib/pendingRoute/usePendingCancel";

interface BackButtonProps {
	style: BoxProps;
	children: ReactNode;
}

/**
 * 뒤로 가기 버튼
 *
 * - 누르면 이전 화면으로 이동
 * - 화면 전환 대기 화면에서는 진행 중인 이동을 취소
 *
 * @param style 호출한 쪽이 정하는 버튼 모양
 */
export default function BackButton({ style, children }: BackButtonProps) {
	const router = useRouter();
	const cancelPending = usePendingCancel();

	return (
		<Box asChild {...style}>
			<button
				type="button"
				aria-label={backButtonCopy.label}
				onClick={() => (cancelPending ? cancelPending() : router.back())}
			>
				{children}
			</button>
		</Box>
	);
}
