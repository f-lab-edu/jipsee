"use client";

import * as Sentry from "@sentry/nextjs";
import { useEffect } from "react";
import { useSession } from "@/entities/session/model/useSession";
import StatusScreen from "@/pages/status/ui/StatusScreen";

interface RootErrorProps {
	error: Error & { digest?: string };
	reset: () => void;
}

/**
 * 오류 > 경계
 *
 * - 예상하지 못한 실패에서 헤더, 푸터, 하단 내비게이션을 둔 일반 오류 화면 출력
 * - 다시 시도는 서버 데이터를 다시 요청하고 오류 경계를 초기화
 * - 경계에 들어온 오류를 Sentry로 전송
 */
export default function RootError({ error, reset }: RootErrorProps) {
	const session = useSession();

	useEffect(() => {
		Sentry.captureException(error);
	}, [error]);

	return <StatusScreen kind="error" session={session} reset={reset} />;
}
