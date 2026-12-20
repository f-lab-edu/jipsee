export function readString(subject: object, key: string): string | undefined {
	const value = (subject as Record<string, unknown>)[key];

	if (typeof value === "string") {
		return value;
	}

	return undefined;
}
