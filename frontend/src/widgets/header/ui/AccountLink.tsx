import { ActionButton } from "@seed-design/react";
import Link from "next/link";
import type { Session } from "@/entities/session/model/session";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";
import { paths } from "@/shared/routes/paths";

interface AccountLinkProps {
	session: Nullable<Session>;
	currentPath: string;
}

export default function AccountLink({
	session,
	currentPath,
}: AccountLinkProps) {
	if (session) {
		return (
			<ActionButton asChild variant="neutralOutline" size="small">
				<Link
					href={paths.me}
					aria-current={currentPath === paths.me ? "page" : undefined}
				>
					내 정보
				</Link>
			</ActionButton>
		);
	}

	return (
		<ActionButton asChild variant="neutralOutline" size="small">
			<Link href={paths.loginWithNext(currentPath)}>로그인</Link>
		</ActionButton>
	);
}
