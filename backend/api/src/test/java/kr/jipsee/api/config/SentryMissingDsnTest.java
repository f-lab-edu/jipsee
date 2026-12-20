package kr.jipsee.api.config;

import org.springframework.test.context.TestPropertySource;

@TestPropertySource(inheritProperties = false, properties = "sentry.environment=production")
class SentryMissingDsnTest extends SentryDisabledTest {}
