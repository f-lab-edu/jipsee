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

	if (decodeURIComponent(currentRoute) !== decodeURIComponent(pathname)) {
		return currentPath;
	}

	if (search === "") {
		return pathname;
	}

	return `${pathname}?${search}`;
}
