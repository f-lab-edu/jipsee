import type { BuildingDeal } from "@/entities/building/model/buildingDeal";
import type { YearMonth } from "@/shared/lib/dates/yearMonth";

export function toDealMonthRange(deals: BuildingDeal[]): {
	from: YearMonth;
	to: YearMonth;
} {
	const monthIndexes = deals.map(
		({ month }) => month.year * 12 + month.month - 1,
	);
	const fromIndex = Math.min(...monthIndexes);
	const toIndex = Math.max(...monthIndexes);

	return {
		from: { year: Math.floor(fromIndex / 12), month: (fromIndex % 12) + 1 },
		to: { year: Math.floor(toIndex / 12), month: (toIndex % 12) + 1 },
	};
}
