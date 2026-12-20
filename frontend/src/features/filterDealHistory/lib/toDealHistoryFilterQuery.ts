import { toMonthIndex } from "@/features/filterDealHistory/lib/toMonthIndex";
import { toYearMonthQuery } from "@/features/filterDealHistory/lib/toYearMonthQuery";
import {
	type DealHistoryFilter,
	dealHistoryQueryKeys,
} from "@/features/filterDealHistory/model/dealHistoryFilter";

export function toDealHistoryFilterQuery(
	filter: DealHistoryFilter,
	defaults: DealHistoryFilter,
	current: URLSearchParams,
): URLSearchParams {
	const query = new URLSearchParams(current);

	for (const key of Object.values(dealHistoryQueryKeys)) {
		query.delete(key);
	}

	if (toMonthIndex(filter.from) !== toMonthIndex(defaults.from)) {
		query.set(dealHistoryQueryKeys.from, toYearMonthQuery(filter.from));
	}

	if (toMonthIndex(filter.to) !== toMonthIndex(defaults.to)) {
		query.set(dealHistoryQueryKeys.to, toYearMonthQuery(filter.to));
	}

	const hasSameTypes =
		filter.types.length === defaults.types.length &&
		defaults.types.every((type) => filter.types.includes(type));

	if (!hasSameTypes) {
		query.set(dealHistoryQueryKeys.types, filter.types.join(","));
	}

	if (filter.areas.length > 0) {
		query.set(dealHistoryQueryKeys.areas, filter.areas.join(","));
	}

	if (filter.amountMin !== null) {
		query.set(dealHistoryQueryKeys.amountMin, String(filter.amountMin));
	}

	if (filter.amountMax !== null) {
		query.set(dealHistoryQueryKeys.amountMax, String(filter.amountMax));
	}

	return query;
}
