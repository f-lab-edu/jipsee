import type { YearMonth } from "@/shared/lib/dates/yearMonth";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

const yearMonthPattern = /^(\d{4})-(\d{2})$/;

export function parseYearMonthQuery(value: string): Nullable<YearMonth> {
	const matched = yearMonthPattern.exec(value);

	if (matched === null) {
		return null;
	}

	const year = Number(matched[1]);
	const month = Number(matched[2]);

	if (month < 1 || month > 12) {
		return null;
	}

	return { year, month };
}
