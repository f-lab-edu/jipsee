import type { Provider } from "@/entities/session/model/session";

export const loginProviders: Record<
	Provider,
	{ label: string; pathSegment: string }
> = {
	GOOGLE: { label: "구글로 계속하기", pathSegment: "google" },
};
