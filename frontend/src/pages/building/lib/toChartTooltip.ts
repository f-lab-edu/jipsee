import { buildingDealCopy } from "@/entities/building/config/buildingDealCopy";
import { formatDealAmount } from "@/entities/building/lib/formatDealAmount";
import { toDealLabel } from "@/entities/building/lib/toDealLabel";
import type { ChartDeal } from "@/pages/building/model/chartDeal";
import { formatYearMonth } from "@/shared/lib/dates/formatYearMonth";

export function toChartTooltip({ deal }: ChartDeal): string[] {
	return [
		formatYearMonth(deal.month),
		toDealLabel(deal),
		`${deal.exclusiveArea}${buildingDealCopy.areaUnit}`,
		formatDealAmount(deal.type, deal.amount, deal.monthlyRent),
	];
}
