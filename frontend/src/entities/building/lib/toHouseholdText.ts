import { buildingRegisterCopy as copy } from "@/entities/building/config/buildingRegisterCopy";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

export function toHouseholdText(count: Nullable<number>): string {
	return count === null ? copy.empty : `${count}${copy.householdSuffix}`;
}
