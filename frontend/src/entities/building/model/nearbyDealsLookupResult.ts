import type { NearbyDealsResult } from "@/entities/building/model/nearbyDealsResult";

export type NearbyDealsLookupResult =
	| { kind: "tooManyRequests" }
	| { kind: "failed" }
	| ({ kind: "found" } & NearbyDealsResult);
