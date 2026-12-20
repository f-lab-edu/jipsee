import { buildingRegisterCopy as copy } from "@/entities/building/config/buildingRegisterCopy";
import type { BuildingRegisterDong } from "@/entities/building/model/buildingRegister";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

function orEmpty(value: Nullable<string>): string {
	return value ? value : copy.empty;
}

function toApproval(date: Nullable<string>): string {
	if (!date || !/^\d{4}/.test(date)) {
		return copy.empty;
	}

	return `${date.slice(0, 4)}${copy.approvalSuffix}`;
}

function toHousehold(count: Nullable<number>): string {
	return count === null ? copy.empty : `${count}${copy.householdSuffix}`;
}

function toFloors(
	above: Nullable<number>,
	underground: Nullable<number>,
): string {
	if (above === null) {
		return copy.empty;
	}

	const aboveText = `${copy.aboveGroundPrefix}${above}${copy.floorSuffix}`;

	if (!underground) {
		return aboveText;
	}

	return `${aboveText}, ${copy.undergroundPrefix}${underground}${copy.floorSuffix}`;
}

function toElevator(count: Nullable<number>): string {
	if (count === null) {
		return copy.empty;
	}

	return count === 0
		? copy.noElevator
		: `${copy.elevatorPrefix}${count}${copy.elevatorSuffix}`;
}

function toParking(count: Nullable<number>): string {
	return count === null
		? copy.empty
		: `${copy.parkingPrefix}${count}${copy.parkingSuffix}`;
}

function toSeismic(value: Nullable<string>): string {
	if (value === "1") {
		return copy.seismicApplied;
	}

	return value === "0" ? copy.seismicNotApplied : copy.empty;
}

export function toBuildingRegisterItems(dong: BuildingRegisterDong): string[] {
	return [
		toApproval(dong.useApprovalDate),
		toHousehold(dong.householdCount),
		toFloors(dong.aboveGroundFloorCount, dong.undergroundFloorCount),
		orEmpty(dong.structureName),
		toElevator(dong.passengerElevatorCount),
		toParking(dong.indoorSelfPropelledParkingCount),
		toSeismic(dong.seismicDesignApplied),
	];
}
