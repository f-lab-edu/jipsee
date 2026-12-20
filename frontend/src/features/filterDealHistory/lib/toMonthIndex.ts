import type { YearMonth } from "@/shared/lib/dates/yearMonth";

export function toMonthIndex(yearMonth: YearMonth): number {
	return yearMonth.year * 12 + yearMonth.month - 1;
}
