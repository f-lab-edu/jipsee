import { toApprovalText } from "@/entities/building/lib/toApprovalText";
import { toElevatorText } from "@/entities/building/lib/toElevatorText";
import { toFloorsText } from "@/entities/building/lib/toFloorsText";
import { toHouseholdText } from "@/entities/building/lib/toHouseholdText";
import { toParkingText } from "@/entities/building/lib/toParkingText";
import { toSeismicText } from "@/entities/building/lib/toSeismicText";
import { toTextOrEmpty } from "@/entities/building/lib/toTextOrEmpty";
import type { BuildingRegisterDong } from "@/entities/building/model/buildingRegister";

export function toBuildingRegisterItems(dong: BuildingRegisterDong): string[] {
	return [
		toApprovalText(dong.useApprovalDate),
		toHouseholdText(dong.householdCount),
		toFloorsText(dong.aboveGroundFloorCount, dong.undergroundFloorCount),
		toTextOrEmpty(dong.structureName),
		toElevatorText(dong.passengerElevatorCount),
		toParkingText(dong.indoorSelfPropelledParkingCount),
		toSeismicText(dong.seismicDesignApplied),
	];
}
