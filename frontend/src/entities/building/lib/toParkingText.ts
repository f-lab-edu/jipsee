import { buildingRegisterCopy as copy } from "@/entities/building/config/buildingRegisterCopy";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

export function toParkingText(count: Nullable<number>): string {
	return count === null
		? copy.empty
		: `${copy.parkingPrefix}${count}${copy.parkingSuffix}`;
}
