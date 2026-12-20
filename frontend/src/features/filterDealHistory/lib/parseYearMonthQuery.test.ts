import { describe, expect, it } from "vitest";
import { parseYearMonthQuery } from "@/features/filterDealHistory/lib/parseYearMonthQuery";

describe("parseYearMonthQuery", () => {
	it("년-월 형식이면 년월을 반환함", () => {
		expect(parseYearMonthQuery("2024-03")).toEqual({ year: 2024, month: 3 });
	});

	it.each(["2024-00", "2024-13", "2024-3", "2024", "abcd-01", ""])(
		"%s는 형식이 아니거나 월이 1~12가 아니므로 null을 반환함",
		(value) => {
			expect(parseYearMonthQuery(value)).toBeNull();
		},
	);
});
