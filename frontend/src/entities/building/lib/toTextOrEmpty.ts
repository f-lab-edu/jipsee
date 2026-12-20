import { buildingRegisterCopy as copy } from "@/entities/building/config/buildingRegisterCopy";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

export function toTextOrEmpty(value: Nullable<string>): string {
	return value ? value : copy.empty;
}
