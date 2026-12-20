import { createContext } from "react";
import type { NearbyDealsCondition } from "@/entities/building/model/nearbyDealsCondition";

export interface NearbyDealsInPlaceActions {
	change: (patch: Partial<NearbyDealsCondition>) => void;
	retry: (() => void) | undefined;
}

export const NearbyDealsInPlaceContext =
	createContext<NearbyDealsInPlaceActions>({
		change: () => undefined,
		retry: undefined,
	});
