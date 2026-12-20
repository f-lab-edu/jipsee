import { withSentryConfig } from "@sentry/nextjs/config";
import type { NextConfig } from "next";
import { getApiUrl } from "./src/shared/api/apiUrl";
import { hasApiUrl } from "./src/shared/api/hasApiUrl";

const sentryOrg = process.env.SENTRY_ORG;
const sentryProject = process.env.SENTRY_PROJECT;
const sentryAuthToken = process.env.SENTRY_AUTH_TOKEN;
const canUploadSourceMaps = Boolean(
	sentryOrg && sentryProject && sentryAuthToken,
);

// 동적 라우트가 아직 없어 cacheComponents, partialPrefetching 비활성
const nextConfig: NextConfig = {
	output: "standalone",
	productionBrowserSourceMaps: canUploadSourceMaps,
	env: { NEXT_PUBLIC_SENTRY_DSN: process.env.SENTRY_DSN ?? "" },
	// 개발 서버에서만 구글 로그인 경로를 백엔드로 전달. 운영에서는 앞단 프록시 담당
	async rewrites() {
		if (process.env.NODE_ENV !== "development" || !hasApiUrl()) {
			return [];
		}

		return ["/oauth2/:path*", "/login/oauth2/:path*"].map((source) => ({
			source,
			destination: `${getApiUrl()}${source}`,
		}));
	},
};

export default withSentryConfig(nextConfig, {
	org: sentryOrg,
	project: sentryProject,
	authToken: sentryAuthToken,
	release: { name: process.env.GITHUB_SHA },
	sourcemaps: {
		disable: !canUploadSourceMaps,
		deleteSourcemapsAfterUpload: true,
	},
	telemetry: false,
	silent: !process.env.CI,
});
