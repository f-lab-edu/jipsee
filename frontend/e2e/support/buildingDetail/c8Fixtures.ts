// 캔버스 보드 S2의 점 그래프 기대 데이터. 거래, 축 문구, 마커 종류를 건물별로 적은 값

export type ChartDeal = {
	y: number;
	m: number;
	kind: "jeonse" | "sale";
	amt: number;
	// 갱신 계약이면 true
	renewal: boolean;
	// 해제된 거래면 true
	cancelled: boolean;
};

export const C8_COLORS = {
	light: {
		jeonse: "rgb(33, 124, 249)",
		sale: "rgb(155, 120, 33)",
	},
	dark: {
		jeonse: "rgb(30, 130, 235)",
		sale: "rgb(202, 144, 28)",
	},
};

// 그래프에 그리는 전세와 매매 거래. 점 순서는 계약 월 최신순임
export const C8_DEALS: Record<string, ChartDeal[]> = {
	default: [
		{
			y: 2026,
			m: 8,
			kind: "jeonse",
			amt: 25000,
			renewal: false,
			cancelled: false,
		},
		{
			y: 2025,
			m: 11,
			kind: "sale",
			amt: 31000,
			renewal: false,
			cancelled: true,
		},
		{
			y: 2025,
			m: 6,
			kind: "jeonse",
			amt: 24000,
			renewal: true,
			cancelled: false,
		},
		{
			y: 2024,
			m: 9,
			kind: "jeonse",
			amt: 23000,
			renewal: false,
			cancelled: false,
		},
		{
			y: 2024,
			m: 2,
			kind: "sale",
			amt: 30500,
			renewal: false,
			cancelled: false,
		},
		{
			y: 2023,
			m: 7,
			kind: "jeonse",
			amt: 22000,
			renewal: false,
			cancelled: false,
		},
	],
	noloc: [
		{
			y: 2026,
			m: 3,
			kind: "jeonse",
			amt: 18000,
			renewal: false,
			cancelled: false,
		},
		{
			y: 2024,
			m: 10,
			kind: "jeonse",
			amt: 17000,
			renewal: true,
			cancelled: false,
		},
		{
			y: 2023,
			m: 5,
			kind: "jeonse",
			amt: 16000,
			renewal: false,
			cancelled: false,
		},
	],
};

// 세로축 금액 문구(위에서 아래)와 가로축 연도 문구. 축 계산 결과를 건물별 값으로 적음
export const C8_AXES: Record<string, { y: string[]; x: string[] }> = {
	default: {
		y: ["3억 2,000만원", "2억 6,000만원", "2억"],
		x: ["2023", "2024", "2025", "2026"],
	},
	noloc: {
		y: ["2억", "1억 7,000만원", "1억 4,000만원"],
		x: ["2023", "2024", "2025", "2026"],
	},
};

export const C8_SET: Record<number, string> = {
	1: "default",
	2: "default",
	4: "noloc",
	5: "default",
};

export const C8_ID_LIST = [1, 4];
