import { initSentry } from "@/shared/lib/sentry/initSentry";

initSentry(process.env.NEXT_PUBLIC_SENTRY_DSN);
