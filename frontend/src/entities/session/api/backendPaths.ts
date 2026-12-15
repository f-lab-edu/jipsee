import type { BackendPath } from "@/entities/session/model/backendPath";

export const backendPaths: Record<"logout" | "withdraw", BackendPath> = {
	logout: {
		method: "POST",
		path: "/logout",
		acceptsRedirect: true,
		failureCode: "logout-failed",
	},
	withdraw: {
		method: "DELETE",
		path: "/users/me",
		acceptsRedirect: false,
		failureCode: "withdraw-failed",
	},
};
