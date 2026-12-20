"use client";

import { useSearchParams } from "next/navigation";
import { useMemo, useSyncExternalStore } from "react";
import type { BuildingDeal } from "@/entities/building/model/buildingDeal";
import { parseDealHistoryFilter } from "@/features/filterDealHistory/lib/parseDealHistoryFilter";
import { toDealHistoryFilterDefaults } from "@/features/filterDealHistory/lib/toDealHistoryFilterDefaults";
import { toDealHistoryFilterQuery } from "@/features/filterDealHistory/lib/toDealHistoryFilterQuery";
import type { DealHistoryFilter } from "@/features/filterDealHistory/model/dealHistoryFilter";
import {
	getDealHistoryResetCount,
	getServerDealHistoryResetCount,
	increaseDealHistoryResetCount,
	subscribeDealHistoryReset,
} from "@/features/filterDealHistory/model/dealHistoryResetCount";

export function useDealHistoryFilter(deals: BuildingDeal[]) {
	const searchParams = useSearchParams();
	const resetCount = useSyncExternalStore(
		subscribeDealHistoryReset,
		getDealHistoryResetCount,
		getServerDealHistoryResetCount,
	);
	const search = searchParams?.toString() ?? "";
	const defaults = useMemo(() => toDealHistoryFilterDefaults(deals), [deals]);
	const filter = useMemo(
		() => parseDealHistoryFilter(new URLSearchParams(search), deals),
		[search, deals],
	);
	const filterQuery = toDealHistoryFilterQuery(
		filter,
		defaults,
		new URLSearchParams(),
	).toString();
	const zoomResetKey = `${filterQuery}|${resetCount}`;

	const replaceQuery = (query: URLSearchParams) => {
		const url = new URL(window.location.href);

		url.search = query.toString();
		window.history.replaceState(
			window.history.state,
			"",
			`${url.pathname}${url.search}`,
		);
	};

	const change = (next: DealHistoryFilter) => {
		replaceQuery(
			toDealHistoryFilterQuery(next, defaults, new URLSearchParams(search)),
		);
	};

	const reset = () => {
		replaceQuery(
			toDealHistoryFilterQuery(defaults, defaults, new URLSearchParams(search)),
		);
		increaseDealHistoryResetCount();
	};

	return { filter, defaults, zoomResetKey, change, reset };
}
