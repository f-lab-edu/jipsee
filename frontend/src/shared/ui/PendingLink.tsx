"use client";

import Link from "next/link";
import type { ComponentProps } from "react";
import { usePendingRoute } from "@/shared/lib/pendingRoute/usePendingRoute";

interface PendingLinkProps
	extends Omit<
		ComponentProps<typeof Link>,
		"href" | "onNavigate" | "replace" | "scroll" | "transitionTypes"
	> {
	href: string;
}

/**
 * 화면 전환 > 대기 화면을 보여 주는 링크
 *
 * - 같은 탭에서 이동할 때만 대기 화면을 보여 주고 이동
 * - 보조 키 클릭, 가운데 클릭, 새 탭 열기는 브라우저 동작 그대로
 */
export default function PendingLink({ href, ...props }: PendingLinkProps) {
	const navigate = usePendingRoute();

	return (
		<Link
			{...props}
			href={href}
			onNavigate={(event) => {
				if (navigate?.(href)) {
					event.preventDefault();
				}
			}}
		/>
	);
}
