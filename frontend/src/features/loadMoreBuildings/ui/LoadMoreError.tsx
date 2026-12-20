import IconExclamationmarkCircleLine from "@karrotmarket/react-monochrome-icon/IconExclamationmarkCircleLine";
import { Box, Flex, Icon, Text } from "@seed-design/react";
import { loadMoreCopy } from "@/features/loadMoreBuildings/config/loadMoreCopy";
import type { LoadMoreStyle } from "@/features/loadMoreBuildings/config/loadMoreStyles";

interface LoadMoreErrorProps {
	message: string;
	style: LoadMoreStyle;
	onRetry: () => void;
}

/**
 * 더 보기 > 오류 띠
 *
 * - role이 alert인 띠에 아이콘과 오류 문구, 다시 시도 버튼 출력
 *
 * @param message 띠에 표시할 문구
 * @param onRetry 다시 시도를 누르면 호출
 */
export default function LoadMoreError({
	message,
	style,
	onRetry,
}: LoadMoreErrorProps) {
	return (
		<Flex role="alert" data-area="search-more-error" {...style.error}>
			<Flex {...style.errorRow}>
				<Icon svg={<IconExclamationmarkCircleLine />} {...style.errorIcon} />
				<Text {...style.errorText}>{message}</Text>
			</Flex>
			<Box asChild {...style.retryButton}>
				<button type="button" onClick={onRetry}>
					<Text {...style.retryText}>{loadMoreCopy.retry}</Text>
				</button>
			</Box>
		</Flex>
	);
}
