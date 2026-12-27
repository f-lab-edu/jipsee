import IconChevronRightLine from "@karrotmarket/react-monochrome-icon/IconChevronRightLine";
import { Box, Icon, Text } from "@seed-design/react";
import Link from "next/link";
import { policyCopy } from "@/pages/policy/config/policyCopy";
import { policyContentStyles } from "@/pages/policy/config/policyStyles";
import type { ResponsiveVariant } from "@/shared/model/responsiveVariant";

interface PolicyEffectiveDateProps {
	layout: ResponsiveVariant;
	effectiveDate: string;
	previousVersionPath?: string;
}

export default function PolicyEffectiveDate({
	layout,
	effectiveDate,
	previousVersionPath,
}: PolicyEffectiveDateProps) {
	const style = policyContentStyles[layout];

	return (
		<Box {...style.effectiveDateBox}>
			<Text
				as="p"
				data-area={`policy-effective-date-${layout}`}
				{...style.effectiveDate}
			>
				{`${policyCopy.effectiveDateLabel} ${effectiveDate}`}
			</Text>
			{previousVersionPath && (
				<Box asChild {...style.previousLink}>
					<Link href={previousVersionPath}>
						<Text {...style.previousLinkText}>
							{policyCopy.previousVersionLabel}
						</Text>
						<Icon svg={<IconChevronRightLine />} {...style.previousLinkIcon} />
					</Link>
				</Box>
			)}
		</Box>
	);
}
