import * as Sentry from "@sentry/nextjs";
import { initSentry } from "@/shared/lib/sentry/initSentry";

initSentry(process.env.SENTRY_DSN, [
	Sentry.httpIntegration({
		sessions: false,
		disableIncomingRequestSpans: true,
	}),
]);
