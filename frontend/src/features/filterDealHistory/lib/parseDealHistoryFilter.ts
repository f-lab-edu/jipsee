import type { BuildingDeal } from "@/entities/building/model/buildingDeal";
import { parseYearMonthQuery } from "@/features/filterDealHistory/lib/parseYearMonthQuery";
import { toDealHistoryFilterDefaults } from "@/features/filterDealHistory/lib/toDealHistoryFilterDefaults";
import { toDealHistoryFilterOptions } from "@/features/filterDealHistory/lib/toDealHistoryFilterOptions";
import { toMonthIndex } from "@/features/filterDealHistory/lib/toMonthIndex";
import {
	type DealHistoryFilter,
	dealHistoryQueryKeys,
	dealHistoryTypes,
} from "@/features/filterDealHistory/model/dealHistoryFilter";
import type { YearMonth } from "@/shared/lib/dates/yearMonth";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

const amountPattern = /^\d+$/;

function parseYearMonth(
	value: Nullable<string>,
	years: number[],
	fallback: YearMonth,
): YearMonth {
	const parsed = value === null ? null : parseYearMonthQuery(value);

	if (parsed === null || !years.includes(parsed.year)) {
		return fallback;
	}

	return parsed;
}

function parseAmount(value: Nullable<string>): Nullable<number> {
	if (value === null || !amountPattern.test(value)) {
		return null;
	}

	return Number(value);
}

export function parseDealHistoryFilter(
	query: URLSearchParams,
	deals: BuildingDeal[],
): DealHistoryFilter {
	const defaults = toDealHistoryFilterDefaults(deals);
	const options = toDealHistoryFilterOptions(deals);
	const rawTypes = query.get(dealHistoryQueryKeys.types);
	const rawAreas = query.get(dealHistoryQueryKeys.areas);
	const rawTypeList = rawTypes === null ? [] : rawTypes.split(",");
	const hasOnlyAllowedTypes =
		rawTypes === "" ||
		(rawTypes !== null &&
			rawTypeList.every((type) =>
				dealHistoryTypes.some((allowed) => allowed === type),
			));
	const from = parseYearMonth(
		query.get(dealHistoryQueryKeys.from),
		options.years,
		defaults.from,
	);
	const to = parseYearMonth(
		query.get(dealHistoryQueryKeys.to),
		options.years,
		defaults.to,
	);
	const isPeriodReversed = toMonthIndex(from) > toMonthIndex(to);
	const amountMin = parseAmount(query.get(dealHistoryQueryKeys.amountMin));
	const amountMax = parseAmount(query.get(dealHistoryQueryKeys.amountMax));
	const isAmountReversed =
		amountMin !== null && amountMax !== null && amountMin > amountMax;
	const requestedAreas =
		rawAreas === null ? [] : rawAreas.split(",").map(Number);

	return {
		from: isPeriodReversed ? defaults.from : from,
		to: isPeriodReversed ? defaults.to : to,
		types: hasOnlyAllowedTypes
			? dealHistoryTypes.filter((type) => rawTypeList.includes(type))
			: defaults.types,
		areas: options.areas.filter((area) => requestedAreas.includes(area)),
		amountMin: isAmountReversed ? null : amountMin,
		amountMax: isAmountReversed ? null : amountMax,
	};
}
