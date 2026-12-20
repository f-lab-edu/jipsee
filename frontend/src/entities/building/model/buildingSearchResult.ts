import type { BuildingSearchPage } from "@/entities/building/model/buildingSearchPage";

export type BuildingSearchResult =
	| { kind: "queryTooShort" }
	| { kind: "tooManyRequests" }
	| { kind: "failed" }
	| ({ kind: "found" } & BuildingSearchPage);

export type BackendBuildingSearchResult = Exclude<
	BuildingSearchResult,
	{ kind: "tooManyRequests" }
>;
