import { describe, expect, it } from "vitest";
import { mixedDeals } from "@/features/filterDealHistory/lib/dealHistoryFixtures";
import { parseDealHistoryFilter } from "@/features/filterDealHistory/lib/parseDealHistoryFilter";
import { toDealHistoryFilterDefaults } from "@/features/filterDealHistory/lib/toDealHistoryFilterDefaults";

const defaults = toDealHistoryFilterDefaults(mixedDeals);

function parse(search: string) {
	return parseDealHistoryFilter(new URLSearchParams(search), mixedDeals);
}

describe("parseDealHistoryFilter", () => {
	it("쿼리가 없으면 기본값을 반환함", () => {
		expect(parse("")).toEqual(defaults);
	});

	it("올바른 쿼리는 항목별로 주소 값대로 적용함", () => {
		expect(
			parse(
				"dealFrom=2024-01&dealTo=2025-03&dealTypes=jeonse,wolse&dealAreas=84&dealAmountMin=1000&dealAmountMax=45000",
			),
		).toEqual({
			from: { year: 2024, month: 1 },
			to: { year: 2025, month: 3 },
			types: ["jeonse", "wolse"],
			areas: [84],
			amountMin: 1000,
			amountMax: 45000,
		});
	});

	it("목록에 없는 년도와 1~12가 아닌 월은 그 항목만 기본값으로 적용함", () => {
		const filter = parse("dealFrom=2010-01&dealTo=2025-13&dealAmountMin=1000");

		expect(filter.from).toEqual(defaults.from);
		expect(filter.to).toEqual(defaults.to);
		expect(filter.amountMin).toBe(1000);
	});

	it("구분 값에 허용 값이 아닌 항목이 섞이면 구분만 기본값으로 적용함", () => {
		const filter = parse("dealTypes=sale,lease&dealAreas=84");

		expect(filter.types).toEqual(defaults.types);
		expect(filter.areas).toEqual([84]);
	});

	it("구분 값이 비어 있으면 세 칩 모두 꺼짐으로 적용함", () => {
		expect(parse("dealTypes=").types).toEqual([]);
	});

	it("면적은 이 건물에 있는 값만 적용하고 남는 값이 없으면 전체로 적용함", () => {
		expect(parse("dealAreas=59.8,100").areas).toEqual([59.8]);
		expect(parse("dealAreas=100,abc").areas).toEqual([]);
	});

	it("숫자가 아닌 금액은 그 항목만 기본값으로 적용함", () => {
		const filter = parse("dealAmountMin=abc&dealAmountMax=2000");

		expect(filter.amountMin).toBeNull();
		expect(filter.amountMax).toBe(2000);
	});

	it("시작 년월이 종료 년월보다 늦은 기간은 시작과 종료 모두 기본값으로 적용함", () => {
		const filter = parse("dealFrom=2025-01&dealTo=2024-01&dealAreas=84");

		expect(filter.from).toEqual(defaults.from);
		expect(filter.to).toEqual(defaults.to);
		expect(filter.areas).toEqual([84]);
	});

	it("최소가 최대보다 큰 금액은 최소와 최대 모두 기본값으로 적용함", () => {
		const filter = parse("dealAmountMin=5000&dealAmountMax=1000");

		expect(filter.amountMin).toBeNull();
		expect(filter.amountMax).toBeNull();
	});
});
