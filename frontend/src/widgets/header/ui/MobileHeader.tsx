import { Box, HStack, Text } from "@seed-design/react";
import Link from "next/link";
import type { ReactNode } from "react";
import { siteMetadata } from "@/shared/config/siteMetadata";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";
import { paths } from "@/shared/routes/paths";
import { headerStyles } from "@/widgets/header/config/headerStyles";
import LogoSymbol from "@/widgets/header/ui/LogoSymbol";

interface MobileHeaderProps {
	back?: ReactNode;
	bottom?: ReactNode;
	accountLink: Nullable<ReactNode>;
}

export default function MobileHeader({
	back,
	bottom,
	accountLink,
}: MobileHeaderProps) {
	const style = headerStyles.mobile;

	return (
		<Box {...style.container}>
			<HStack {...style.row}>
				<HStack {...style.leftGroup}>
					{back}
					<Link href={paths.home} aria-label={`${siteMetadata.name} 홈`}>
						<HStack {...style.brandLink}>
							<LogoSymbol size={style.logoSize} />
							<Text {...style.serviceName}>{siteMetadata.name}</Text>
						</HStack>
					</Link>
				</HStack>
				{accountLink}
			</HStack>
			{bottom}
		</Box>
	);
}
