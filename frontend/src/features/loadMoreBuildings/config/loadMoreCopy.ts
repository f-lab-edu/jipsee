import { commonCopy } from "@/shared/config/commonCopy";
import { statusCopy } from "@/shared/config/statusCopy";

export const loadMoreCopy = {
	more: "더 보기",
	loading: "불러오는 중",
	error: commonCopy.temporaryError,
	tooManyRequests: statusCopy.tooManyRequests.titleLines.join(" "),
	retry: commonCopy.retry,
	loadedSuffix: "건을 더 불러왔어요",
} as const;
