import { toPositiveId } from "@/shared/lib/ids/toPositiveId";
import { paths } from "@/shared/routes/paths";

/** 화면 전환 > 지난 대화 경로인지 판단 */
export function isChatDetailPath(pathname: string): boolean {
	const prefix = `${paths.chat}/`;

	return (
		pathname.startsWith(prefix) &&
		toPositiveId(pathname.slice(prefix.length)) !== null
	);
}
