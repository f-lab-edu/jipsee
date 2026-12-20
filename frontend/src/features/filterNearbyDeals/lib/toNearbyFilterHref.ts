import type { NearbyDealsCondition } from "@/entities/building/model/nearbyDealsCondition";
import { paths } from "@/shared/routes/paths";

export function toNearbyFilterHref(
	buildingId: string,
	condition: NearbyDealsCondition,
	change: Partial<NearbyDealsCondition>,
	current: URLSearchParams,
): string {
	const next = { ...condition, ...change };
	const query = new URLSearchParams(current);

	query.set("period", String(next.period));
	query.set("type", next.type);

	return `${paths.building(buildingId)}?${query.toString()}`;
}
