import { toDealMonthRange } from "@/entities/building/lib/toDealMonthRange";
import type { BuildingDeal } from "@/entities/building/model/buildingDeal";
import {
	type DealHistoryFilter,
	dealHistoryTypes,
} from "@/features/filterDealHistory/model/dealHistoryFilter";

export function toDealHistoryFilterDefaults(
	deals: BuildingDeal[],
): DealHistoryFilter {
	const { from, to } = toDealMonthRange(deals);

	return {
		from,
		to,
		types: [...dealHistoryTypes],
		areas: [],
		amountMin: null,
		amountMax: null,
	};
}
