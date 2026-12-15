import type { Metadata, ResolvingMetadata } from "next";
import { notFound } from "next/navigation";
import { getSessionOrNull } from "@/entities/session/api/getSessionOrNull";
import { termsDocument } from "@/pages/policy/config/termsDocument";
import PolicyDocumentPage from "@/pages/policy/ui/PolicyDocumentPage";
import { phase2RoutesEnabled } from "@/shared/config/phase2Routes";
import { toPageMetadata } from "@/shared/lib/metadata/toPageMetadata";
import { paths } from "@/shared/routes/paths";

/**
 * 이용약관 > 메타데이터
 *
 * - 제목을 이용약관으로 생성
 */
export async function generateMetadata(
	_props: PageProps<"/policies/terms">,
	parent: ResolvingMetadata,
): Promise<Metadata> {
	return toPageMetadata(termsDocument.title, parent);
}

/**
 * 이용약관 > 페이지
 *
 * - phase2RoutesEnabled가 false이면 404로 처리
 * - 로그인 여부와 상관없이 접근 가능
 */
export default async function Page() {
	if (!phase2RoutesEnabled) {
		notFound();
	}

	const session = await getSessionOrNull();

	return (
		<PolicyDocumentPage
			session={session}
			currentPath={paths.terms}
			policyDocument={termsDocument}
		/>
	);
}
