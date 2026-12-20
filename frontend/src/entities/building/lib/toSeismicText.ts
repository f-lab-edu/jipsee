import { buildingRegisterCopy as copy } from "@/entities/building/config/buildingRegisterCopy";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

export function toSeismicText(value: Nullable<string>): string {
	if (value === "1") {
		return copy.seismicApplied;
	}

	return value === "0" ? copy.seismicNotApplied : copy.empty;
}
