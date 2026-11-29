import { getNearbyDealsPage } from "@/entities/building/api/getNearbyDealsPage";
import { toNearbyCondition } from "@/pages/building/lib/toNearbyCondition";

export const dynamic = "force-dynamic";

/**
 * API > 건물 주변 전월세 거래
 *
 * - period, type, page 쿼리로 주변 거래 한 페이지 조회
 * - 조회가 실패하면 502와 코드 NEARBY_DEALS_FAILED 반환
 * - 그 밖에는 거래 목록과 hasNext, totalCount 반환
 */
export async function GET(
	request: Request,
	{ params }: RouteContext<"/api/buildings/[id]/nearby-deals">,
) {
	const id = decodeURIComponent((await params).id);
	const { searchParams } = new URL(request.url);
	const condition = toNearbyCondition(Object.fromEntries(searchParams));
	const page = Number(searchParams.get("page") ?? 0);

	try {
		return Response.json(await getNearbyDealsPage(id, condition, page));
	} catch {
		return Response.json({ code: "NEARBY_DEALS_FAILED" }, { status: 502 });
	}
}
