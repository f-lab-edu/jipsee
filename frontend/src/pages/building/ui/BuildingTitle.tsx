import { Box, Icon, Text, VStack } from "@seed-design/react";
import { buildingTitleStyles } from "@/pages/building/config/buildingTitleStyles";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";
import BackButton from "@/shared/ui/BackButton";
import HeaderBackIcon from "@/widgets/header/ui/HeaderBackIcon";

interface BuildingTitleProps {
	name: Nullable<string>;
	address: string;
}

export default function BuildingTitle({ name, address }: BuildingTitleProps) {
	const style = buildingTitleStyles;

	return (
		<VStack data-area="building-title" {...style.root}>
			<Box data-area="building-title-row" {...style.row}>
				<BackButton style={style.backButton}>
					<Icon svg={<HeaderBackIcon />} {...style.backIcon} />
				</BackButton>
				<VStack {...style.titleGroup}>
					<Text as="h1" {...style.title}>
						{name ?? address}
					</Text>
					{name !== null && <Text {...style.address}>{address}</Text>}
				</VStack>
			</Box>
		</VStack>
	);
}
