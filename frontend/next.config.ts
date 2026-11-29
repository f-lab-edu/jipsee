import type { NextConfig } from "next";

// 동적 라우트가 아직 없어 cacheComponents, partialPrefetching 비활성
const nextConfig: NextConfig = {
	output: "standalone",
};

export default nextConfig;
