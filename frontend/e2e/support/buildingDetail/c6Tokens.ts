// 거래 이력 이후 섹션이 쓰는 Seed 토큰 hex 기대값 (라이트와 다크)
export const C6_TOKENS = {
	light: {
		fgNeutral: "#1a1c20",
		fgMuted: "#555d6d",
		fgSubtle: "#868b94",
		layerDefault: "#ffffff",
		layerBasement: "#f3f4f5",
		strokeWeak: "#dcdee3",
	},
	dark: {
		fgNeutral: "#f3f4f5",
		fgMuted: "#dcdee3",
		fgSubtle: "#b0b3ba",
		layerDefault: "#16171b",
		layerBasement: "#000000",
		strokeWeak: "#393d46",
	},
};

export type C6Tokens = (typeof C6_TOKENS)[keyof typeof C6_TOKENS];
