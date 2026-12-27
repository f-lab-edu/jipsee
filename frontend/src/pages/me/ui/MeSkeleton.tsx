"use client";

import { Box, VStack } from "@seed-design/react";
import { useSession } from "@/entities/session/model/useSession";
import { meStyles } from "@/pages/me/config/meStyles";
import { paths } from "@/shared/routes/paths";
import ResponsiveLayout from "@/shared/ui/ResponsiveLayout";
import ResultSkeleton from "@/shared/ui/ResultSkeleton";
import Header from "@/widgets/header/ui/Header";
import HeaderBackButton from "@/widgets/header/ui/HeaderBackButton";

/**
 * 내 정보 > 로딩 화면
 *
 * - 내 정보 화면과 같은 헤더 아래 본문 자리에 스켈레톤 출력
 */
export default function MeSkeleton() {
	const session = useSession();
	const style = meStyles;

	return (
		<>
			<Header
				session={session}
				currentPath={paths.me}
				mobileBack={<HeaderBackButton />}
			/>
			<VStack as="main" data-area="main" {...style.main}>
				<ResponsiveLayout
					testId="me-skeleton"
					fillsHeight
					mobile={
						<VStack {...style.mobileBody}>
							<Box {...style.mobileTitleBox}>
								<ResultSkeleton />
							</Box>
						</VStack>
					}
					desktop={
						<VStack {...style.desktopBody}>
							<VStack {...style.desktopColumn}>
								<ResultSkeleton />
							</VStack>
						</VStack>
					}
				/>
			</VStack>
		</>
	);
}
