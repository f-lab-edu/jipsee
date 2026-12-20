import { toDealMonthRange } from "@/entities/building/lib/toDealMonthRange";
import type { BuildingDeal } from "@/entities/building/model/buildingDeal";

export function toDealHistoryFilterOptions(deals: BuildingDeal[]): {
	years: number[];
	areas: number[];
} {
	const { from, to } = toDealMonthRange(deals);
	const years = Array.from(
		{ length: to.year - from.year + 1 },
		(_, index) => from.year + index,
	);
	const areas = [...new Set(deals.map((deal) => deal.exclusiveArea))].sort(
		(left, right) => left - right,
	);

	return { years, areas };
}
