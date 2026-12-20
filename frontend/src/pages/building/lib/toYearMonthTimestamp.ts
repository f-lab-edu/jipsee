import type { YearMonth } from "@/shared/lib/dates/yearMonth";

export function toYearMonthTimestamp({ year, month }: YearMonth): number {
	return new Date(year, month - 1, 1).getTime();
}
