import { toMonthIndex } from "@/features/filterDealHistory/lib/toMonthIndex";
import type { DealHistoryFilter } from "@/features/filterDealHistory/model/dealHistoryFilter";

export function alignDealHistoryFilter(
	filter: DealHistoryFilter,
	changed: keyof Pick<
		DealHistoryFilter,
		"from" | "to" | "amountMin" | "amountMax"
	>,
): DealHistoryFilter {
	if (
		changed === "from" &&
		toMonthIndex(filter.from) > toMonthIndex(filter.to)
	) {
		return { ...filter, to: filter.from };
	}

	if (changed === "to" && toMonthIndex(filter.from) > toMonthIndex(filter.to)) {
		return { ...filter, from: filter.to };
	}

	const { amountMin, amountMax } = filter;

	if (amountMin === null || amountMax === null || amountMin <= amountMax) {
		return filter;
	}

	if (changed === "amountMin") {
		return { ...filter, amountMax: amountMin };
	}

	if (changed === "amountMax") {
		return { ...filter, amountMin: amountMax };
	}

	return filter;
}
