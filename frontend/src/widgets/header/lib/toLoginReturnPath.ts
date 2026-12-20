import type { Nullable } from "@/shared/lib/utilityTypes/nullable";

export function toLoginReturnPath(
	currentPath: string,
	pathname: Nullable<string>,
	search: Nullable<string>,
) {
	if (pathname === null || search === null) {
		return currentPath;
	}

	const [currentRoute] = currentPath.split("?");

	try {
		if (decodeURIComponent(currentRoute) !== decodeURIComponent(pathname)) {
			return currentPath;
		}
	} catch (error) {
		if (error instanceof URIError) {
			return currentPath;
		}

		throw error;
	}

	if (search === "") {
		return pathname;
	}

	return `${pathname}?${search}`;
}
