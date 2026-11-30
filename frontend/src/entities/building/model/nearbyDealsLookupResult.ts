import type { NearbyDealsResult } from "@/entities/building/model/nearbyDealsResult";

export type NearbyDealsLookupResult =
	| { kind: "failed" }
	| ({ kind: "found" } & NearbyDealsResult);
