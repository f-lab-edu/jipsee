import { getSessionOrNull } from "@/entities/session/api/getSessionOrNull";
import PageColumn from "@/shared/ui/PageColumn";
import BottomNav from "@/widgets/bottomNav/ui/BottomNav";
import Footer from "@/widgets/footer/ui/Footer";

/**
 * 정책 > 레이아웃
 *
 * - 페이지 내용 아래에 푸터 출력
 * - 1280 미만에서 열은 흰색이고, 열의 마지막 자식으로 하단 내비게이션 출력
 */
export default async function PolicyLayout({ children }: LayoutProps<"/">) {
	const session = await getSessionOrNull();

	return (
		<PageColumn>
			{children}
			<Footer />
			<BottomNav session={session} />
		</PageColumn>
	);
}
