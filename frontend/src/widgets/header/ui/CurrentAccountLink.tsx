"use client";

import { usePathname, useSearchParams } from "next/navigation";
import type { Session } from "@/entities/session/model/session";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";
import { toLoginReturnPath } from "@/widgets/header/lib/toLoginReturnPath";
import AccountLink from "@/widgets/header/ui/AccountLink";

interface CurrentAccountLinkProps {
	session: Nullable<Session>;
	currentPath: string;
}

export default function CurrentAccountLink({
	session,
	currentPath,
}: CurrentAccountLinkProps) {
	const pathname = usePathname();
	const searchParams = useSearchParams();
	const returnPath = toLoginReturnPath(
		currentPath,
		pathname,
		searchParams?.toString() ?? null,
	);

	return <AccountLink session={session} currentPath={returnPath} />;
}
