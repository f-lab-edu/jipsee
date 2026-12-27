import type { Metadata, ResolvingMetadata } from "next";
import { notFound } from "next/navigation";
import { getSessionOrNull } from "@/entities/session/api/getSessionOrNull";
import { privacyDocument20261117 } from "@/pages/policy/config/privacyDocument20261117";
import PolicyDocumentPage from "@/pages/policy/ui/PolicyDocumentPage";
import { phase2RoutesEnabled } from "@/shared/config/phase2Routes";
import { toPageMetadata } from "@/shared/lib/metadata/toPageMetadata";
import { paths } from "@/shared/routes/paths";

export async function generateMetadata(
	_props: PageProps<"/policies/privacy/2026-11-17">,
	parent: ResolvingMetadata,
): Promise<Metadata> {
	return toPageMetadata(privacyDocument20261117.title, parent);
}

export default async function Page() {
	if (!phase2RoutesEnabled) {
		notFound();
	}

	const session = await getSessionOrNull();

	return (
		<PolicyDocumentPage
			session={session}
			currentPath={paths.privacyPrevious}
			policyDocument={privacyDocument20261117}
		/>
	);
}
