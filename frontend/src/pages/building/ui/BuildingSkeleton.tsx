"use client";

import { Box, VStack } from "@seed-design/react";
import { useSession } from "@/entities/session/model/useSession";
import { buildingSkeletonStyles } from "@/pages/building/config/buildingSkeletonStyles";
import ContentContainer from "@/shared/ui/ContentContainer";
import ResultSkeleton from "@/shared/ui/ResultSkeleton";
import Footer from "@/widgets/footer/ui/Footer";
import BuildingHeader from "@/widgets/header/ui/BuildingHeader";

interface BuildingSkeletonProps {
	currentPath: string;
}

/**
 * 건물 상세 > 로딩 화면
 *
 * - 건물 상세 화면과 같은 헤더와 푸터 출력
 * - 본문 자리에 스켈레톤 출력
 */
export default function BuildingSkeleton({
	currentPath,
}: BuildingSkeletonProps) {
	const session = useSession();
	const style = buildingSkeletonStyles;

	return (
		<>
			<BuildingHeader session={session} currentPath={currentPath} />
			<VStack as="main" data-area="main" {...style.main}>
				<ContentContainer>
					<Box data-testid="building-route-loading" {...style.body}>
						<ResultSkeleton />
					</Box>
				</ContentContainer>
			</VStack>
			<Footer />
		</>
	);
}
