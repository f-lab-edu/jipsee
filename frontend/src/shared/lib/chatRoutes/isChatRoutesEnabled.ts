import { chatRoutesEnabled } from "@/shared/config/chatRoutes";

export function isChatRoutesEnabled(): boolean {
	return (
		chatRoutesEnabled ||
		(process.env.NODE_ENV !== "production" &&
			process.env.CHAT_ROUTES_FORCE_ENABLED === "true")
	);
}
