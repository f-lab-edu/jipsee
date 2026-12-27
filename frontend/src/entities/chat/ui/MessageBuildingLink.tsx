import { Box, Icon, Text } from "@seed-design/react";
import { chatMessageCopy } from "@/entities/chat/config/chatMessageCopy";
import { chatMessageStyles } from "@/entities/chat/config/chatMessageStyles";
import type { ChatBuildingLink } from "@/entities/chat/model/chatBuildingLink";
import { paths } from "@/shared/routes/paths";
import ChevronRightIcon from "@/shared/ui/ChevronRightIcon";
import PendingLink from "@/shared/ui/PendingLink";

interface MessageBuildingLinkProps {
	building: ChatBuildingLink;
}

/** 채팅 > 답변 속 건물 상세 링크 */
export default function MessageBuildingLink({
	building,
}: MessageBuildingLinkProps) {
	const style = chatMessageStyles;

	return (
		<Box asChild {...style.buildingLink}>
			<PendingLink href={paths.building(building.id)}>
				<Text {...style.buildingLinkText}>
					{`${building.name} ${chatMessageCopy.buildingDetail}`}
				</Text>
				<Icon
					svg={<ChevronRightIcon strokeWidth={2.2} />}
					{...style.buildingLinkIcon}
				/>
			</PendingLink>
		</Box>
	);
}
