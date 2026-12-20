import { buildingRegisterCopy as copy } from "@/entities/building/config/buildingRegisterCopy";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

export function toFloorsText(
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
