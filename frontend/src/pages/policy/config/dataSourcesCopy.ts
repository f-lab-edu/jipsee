import { commonCopy } from "@/shared/config/commonCopy";
import { pageTitleCopy } from "@/shared/config/pageTitleCopy";

export const dataSourcesCopy = {
	title: pageTitleCopy.dataSources,
	noticeLabel: "데이터 한계 안내",
	noticeLines: [
		commonCopy.confirmedDateNotice,
		"거래가 공개되기까지 시간이 걸려 늦게 나타나는 거래도 있어요",
	],
	priceNotice: {
		prefix: "공시가격은 직접 보여 주지 않아요. ",
		linkLabel: "부동산공시가격 알리미",
		suffix: "에서 확인해 주세요",
		href: "https://www.realtyprice.kr",
	},
} as const;
