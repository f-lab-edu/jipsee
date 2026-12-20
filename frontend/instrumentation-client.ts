import * as Sentry from "@sentry/nextjs";
import { createSentryOptions } from "@/shared/lib/sentry/createSentryOptions";

Sentry.init(createSentryOptions(process.env.NEXT_PUBLIC_SENTRY_DSN));
