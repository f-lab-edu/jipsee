import type { DealContract } from "@/entities/building/model/dealContract";
import type { RentDealType } from "@/entities/building/model/rentDealType";
import type { YearMonth } from "@/shared/lib/dates/yearMonth";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

export type NearbyDeal = {
	id: number;
	buildingId: string;
	type: RentDealType;
	buildingName: string;
	month: YearMonth;
	contract: Nullable<DealContract>;
	exclusiveArea: number;
	amount: number;
	monthlyRent: Nullable<number>;
};
