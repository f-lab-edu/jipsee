import type { DealContract } from "@/entities/building/model/dealContract";
import type { RentDealType } from "@/entities/building/model/rentDealType";
import type { YearMonth } from "@/shared/lib/dates/yearMonth";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

// GET /buildings/{id} 응답의 data 필드. 거래는 계약 월 최신순이고 null 필드도 키를 유지함
export interface BuildingDetailResponse {
	id: string;
	name: Nullable<string>;
	address: string;
	register: Nullable<BuildingRegisterResponse>;
	deals: BuildingDealResponse[];
}

export interface BuildingRegisterResponse {
	dongs: BuildingRegisterDongResponse[];
}

export interface BuildingRegisterDongResponse {
	dongName: Nullable<string>;
	useApprovalDate: Nullable<string>;
	householdCount: Nullable<number>;
	aboveGroundFloorCount: Nullable<number>;
	undergroundFloorCount: Nullable<number>;
	structureName: Nullable<string>;
	passengerElevatorCount: Nullable<number>;
	indoorSelfPropelledParkingCount: Nullable<number>;
	seismicDesignApplied: Nullable<string>;
}

export interface BuildingDealResponse {
	// {type}-{원본 id} 형식
	id: string;
	month: YearMonth;
	type: RentDealType | "sale";
	contract: Nullable<DealContract>;
	exclusiveArea: number;
	amount: number;
	monthlyRent: Nullable<number>;
	cancelled: boolean;
}
