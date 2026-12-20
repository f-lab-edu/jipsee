import { describe, expect, it } from "vitest";
import { toYearMonthQuery } from "@/features/filterDealHistory/lib/toYearMonthQuery";

describe("toYearMonthQuery", () => {
	it("월을 두 자리로 맞춰 년-월 형식으로 반환함", () => {
		expect(toYearMonthQuery({ year: 2024, month: 3 })).toBe("2024-03");
	});
});
