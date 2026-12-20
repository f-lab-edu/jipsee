import { buildingRegisterCopy as copy } from "@/entities/building/config/buildingRegisterCopy";
import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

export function toApprovalText(date: Nullable<string>): string {
	if (!date || !/^\d{4}/.test(date)) {
		return copy.empty;
	}

	return `${date.slice(0, 4)}${copy.approvalSuffix}`;
}
