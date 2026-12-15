import type { NextConfig } from "next";
import { getApiUrl } from "./src/shared/api/apiUrl";
import { hasApiUrl } from "./src/shared/api/hasApiUrl";

// 동적 라우트가 아직 없어 cacheComponents, partialPrefetching 비활성
const nextConfig: NextConfig = {
	output: "standalone",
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

export default nextConfig;
