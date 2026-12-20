import { describe, expect, it, vi } from "vitest";
import {
	getDealHistoryResetCount,
	getServerDealHistoryResetCount,
	increaseDealHistoryResetCount,
	subscribeDealHistoryReset,
} from "@/features/filterDealHistory/model/dealHistoryResetCount";

describe("dealHistoryResetCount", () => {
	it("횟수를 올리면 구독자에게 알리고 구독을 해제하면 알리지 않음", () => {
		const listener = vi.fn();
		const before = getDealHistoryResetCount();
		const unsubscribe = subscribeDealHistoryReset(listener);

		increaseDealHistoryResetCount();
		unsubscribe();
		increaseDealHistoryResetCount();

		expect(listener).toHaveBeenCalledTimes(1);
		expect(getDealHistoryResetCount()).toBe(before + 2);
	});

	it("서버 값은 항상 0임", () => {
		increaseDealHistoryResetCount();

		expect(getServerDealHistoryResetCount()).toBe(0);
	});
});
