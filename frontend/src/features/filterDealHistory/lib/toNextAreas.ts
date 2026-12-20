export const allAreasValue = "all";

export function toNextAreas(previous: string[], next: string[]): number[] {
	const added = next.find((value) => !previous.includes(value));

	if (added === allAreasValue) {
		return [];
	}

	return next.filter((value) => value !== allAreasValue).map(Number);
}
