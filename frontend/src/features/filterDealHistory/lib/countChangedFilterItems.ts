import { toMonthIndex } from "@/features/filterDealHistory/lib/toMonthIndex";
import type { DealHistoryFilter } from "@/features/filterDealHistory/model/dealHistoryFilter";

export function countChangedFilterItems(
	filter: DealHistoryFilter,
	defaults: DealHistoryFilter,
): number {
	const isPeriodChanged =
		toMonthIndex(filter.from) !== toMonthIndex(defaults.from) ||
		toMonthIndex(filter.to) !== toMonthIndex(defaults.to);
	const isTypesChanged =
		filter.types.length !== defaults.types.length ||
		!defaults.types.every((type) => filter.types.includes(type));
	const isAreasChanged = filter.areas.length > 0;
	const isAmountChanged =
		filter.amountMin !== defaults.amountMin ||
		filter.amountMax !== defaults.amountMax;

	return [
		isPeriodChanged,
		isTypesChanged,
		isAreasChanged,
		isAmountChanged,
	].filter(Boolean).length;
}
