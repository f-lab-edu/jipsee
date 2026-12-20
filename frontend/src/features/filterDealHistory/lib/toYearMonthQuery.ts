import type { YearMonth } from "@/shared/lib/dates/yearMonth";

export function toYearMonthQuery(yearMonth: YearMonth): string {
	return `${yearMonth.year}-${String(yearMonth.month).padStart(2, "0")}`;
}
