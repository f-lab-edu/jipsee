export type ChartDeal = {
	y: number;
	m: number;
	kind: "jeonse" | "sale";
	amt: number;
	renewal: boolean;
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

export const C8_SET: Record<number, string> = {
	1: "default",
	2: "default",
	4: "noloc",
	5: "default",
};

export const C8_ID_LIST = [1, 4];
