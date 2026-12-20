import type { BuildingDeal } from "@/entities/building/model/buildingDeal";

export function createDeal(overrides: Partial<BuildingDeal>): BuildingDeal {
	return {
		id: "sale-1",
		month: { year: 2024, month: 3 },
		type: "sale",
		contract: null,
		exclusiveArea: 59.8,
		amount: 50000,
		monthlyRent: null,
		cancelled: false,
		...overrides,
	};
}

export const mixedDeals: BuildingDeal[] = [
	createDeal({
		id: "sale-1",
		month: { year: 2023, month: 5 },
		type: "sale",
		exclusiveArea: 59.8,
		amount: 50000,
	}),
	createDeal({
		id: "jeonse-1",
		month: { year: 2024, month: 3 },
		type: "jeonse",
		contract: "new",
		exclusiveArea: 59.8,
		amount: 30000,
	}),
	createDeal({
		id: "wolse-1",
		month: { year: 2025, month: 1 },
		type: "wolse",
		contract: "new",
		exclusiveArea: 84,
		amount: 5000,
		monthlyRent: 80,
	}),
	createDeal({
		id: "jeonse-2",
		month: { year: 2025, month: 6 },
		type: "jeonse",
		contract: "renewal",
		exclusiveArea: 84,
		amount: 40000,
	}),
];
