import { Skeleton, VStack } from "@seed-design/react";
import {
	resultSkeletonRowKeys,
	resultSkeletonStyles,
} from "@/shared/config/resultSkeletonStyles";

/**
 * 공통 > 결과 영역 스켈레톤
 *
 * - 결과 영역을 다시 조회하는 동안 결과 대신 같은 높이의 행 5개 출력
 * - 문구 없이 스켈레톤만 출력하고 보조 기술에는 노출하지 않음
 */
export default function ResultSkeleton() {
	const style = resultSkeletonStyles;

	return (
		<VStack aria-hidden data-testid="result-skeleton" {...style.container}>
			{resultSkeletonRowKeys.map((key) => (
				<Skeleton key={key} {...style.row} />
			))}
		</VStack>
	);
}
