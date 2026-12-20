import { dealHistoryFilterCopy } from "@/features/filterDealHistory/config/dealHistoryFilterCopy";

export function toFilterToggleLabel(changedCount: number): string {
	if (changedCount === 0) {
		return dealHistoryFilterCopy.toggle;
	}

	return `${dealHistoryFilterCopy.toggle} ${changedCount}`;
}
