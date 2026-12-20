import { buildingRegisterCopy as copy } from "@/entities/building/config/buildingRegisterCopy";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

export function toElevatorText(count: Nullable<number>): string {
	if (count === null) {
		return copy.empty;
	}

	return count === 0
		? copy.noElevator
		: `${copy.elevatorPrefix}${count}${copy.elevatorSuffix}`;
}
