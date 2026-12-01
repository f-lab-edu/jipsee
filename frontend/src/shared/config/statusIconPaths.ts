import type { StatusKind } from "@/shared/model/statusKind";

// 시안의 서류에 엑스, 경고 삼각형과 같은 모양
export const statusIconPaths: Record<StatusKind, readonly string[]> = {
	notFound: ["M7 3h7l4 4v14H7z", "M14 3v4h4", "M10 13l4 4", "M14 13l-4 4"],
	error: ["M12 4l9 16H3z", "M12 10v4", "M12 17v.01"],
};
