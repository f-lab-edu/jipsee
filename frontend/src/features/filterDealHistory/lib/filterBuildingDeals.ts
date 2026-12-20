import type { BuildingDeal } from "@/entities/building/model/buildingDeal";
import { toMonthIndex } from "@/features/filterDealHistory/lib/toMonthIndex";
import type { DealHistoryFilter } from "@/features/filterDealHistory/model/dealHistoryFilter";

export function filterBuildingDeals(
	deals: BuildingDeal[],
	filter: DealHistoryFilter,
): BuildingDeal[] {
	const fromIndex = toMonthIndex(filter.from);
	const toIndex = toMonthIndex(filter.to);

	return deals.filter((deal) => {
		const monthIndex = toMonthIndex(deal.month);

		return (
			monthIndex >= fromIndex &&
			monthIndex <= toIndex &&
			filter.types.includes(deal.type) &&
			(filter.areas.length === 0 ||
				filter.areas.includes(deal.exclusiveArea)) &&
			(filter.amountMin === null || deal.amount >= filter.amountMin) &&
			(filter.amountMax === null || deal.amount <= filter.amountMax)
		);
	});
}
