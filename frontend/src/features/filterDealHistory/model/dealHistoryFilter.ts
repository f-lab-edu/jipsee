import type { BuildingDeal } from "@/entities/building/model/buildingDeal";
import type { YearMonth } from "@/shared/lib/dates/yearMonth";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

export const dealHistoryTypes = [
	"sale",
	"jeonse",
	"wolse",
] as const satisfies readonly BuildingDeal["type"][];

export const dealHistoryQueryKeys = {
	from: "dealFrom",
	to: "dealTo",
	types: "dealTypes",
	areas: "dealAreas",
	amountMin: "dealAmountMin",
	amountMax: "dealAmountMax",
} as const;

export type DealHistoryFilter = {
	from: YearMonth;
	to: YearMonth;
	types: BuildingDeal["type"][];
	areas: number[];
	amountMin: Nullable<number>;
	amountMax: Nullable<number>;
};
