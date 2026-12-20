import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

export type BuildingRegisterDong = {
	dongName: Nullable<string>;
	useApprovalDate: Nullable<string>;
	householdCount: Nullable<number>;
	aboveGroundFloorCount: Nullable<number>;
	undergroundFloorCount: Nullable<number>;
	structureName: Nullable<string>;
	passengerElevatorCount: Nullable<number>;
	indoorSelfPropelledParkingCount: Nullable<number>;
	seismicDesignApplied: Nullable<string>;
};

export type BuildingRegister = {
	dongs: BuildingRegisterDong[];
};
