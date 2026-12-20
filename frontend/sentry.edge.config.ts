import { initSentry } from "@/shared/lib/sentry/initSentry";

initSentry(process.env.SENTRY_DSN);
