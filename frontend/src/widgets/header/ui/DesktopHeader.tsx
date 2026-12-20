import { Box, HStack, Text } from "@seed-design/react";
import Link from "next/link";
import type { ReactNode } from "react";
import { siteMetadata } from "@/shared/config/siteMetadata";
import { paths } from "@/shared/routes/paths";
import ContentContainer from "@/shared/ui/ContentContainer";
import { headerStyles } from "@/widgets/header/config/headerStyles";
import LogoSymbol from "@/widgets/header/ui/LogoSymbol";

interface DesktopHeaderProps {
	accountLink: ReactNode;
}

export default function DesktopHeader({ accountLink }: DesktopHeaderProps) {
	const style = headerStyles.desktop;

	return (
		<Box {...style.container}>
			<ContentContainer>
				<HStack {...style.row}>
					<Link href={paths.home} aria-label={`${siteMetadata.name} 홈`}>
						<HStack {...style.brandLink}>
							<LogoSymbol size={style.logoSize} />
							<Text {...style.serviceName}>{siteMetadata.name}</Text>
						</HStack>
					</Link>
					{accountLink}
				</HStack>
			</ContentContainer>
		</Box>
	);
}
