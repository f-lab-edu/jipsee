import { Box } from "@seed-design/react";
import { type ReactNode, Suspense } from "react";
import type { Session } from "@/entities/session/model/session";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";
import ResponsiveLayout from "@/shared/ui/ResponsiveLayout";
import { headerRootStyles } from "@/widgets/header/config/headerRootStyles";
import AccountLink from "@/widgets/header/ui/AccountLink";
import CurrentAccountLink from "@/widgets/header/ui/CurrentAccountLink";
import DesktopHeader from "@/widgets/header/ui/DesktopHeader";
import MobileHeader from "@/widgets/header/ui/MobileHeader";

interface HeaderProps {
	session: Nullable<Session>;
	currentPath?: string;
	mobileBack?: ReactNode;
	mobileBottom?: ReactNode;
}

export default function Header({
	session,
	currentPath,
	mobileBack,
	mobileBottom,
}: HeaderProps) {
	let desktopAccountLink: ReactNode = null;
	let mobileAccountLink: Nullable<ReactNode> = null;

	if (currentPath !== undefined) {
		desktopAccountLink = (
			<Suspense
				fallback={<AccountLink session={session} currentPath={currentPath} />}
			>
				<CurrentAccountLink session={session} currentPath={currentPath} />
			</Suspense>
		);

		if (!session) {
			mobileAccountLink = desktopAccountLink;
		}
	}

	return (
		<Box as="header" {...headerRootStyles.root}>
			<ResponsiveLayout
				testId="header"
				mobile={
					<MobileHeader
						back={mobileBack}
						bottom={mobileBottom}
						accountLink={mobileAccountLink}
					/>
				}
				desktop={<DesktopHeader accountLink={desktopAccountLink} />}
			/>
		</Box>
	);
}
