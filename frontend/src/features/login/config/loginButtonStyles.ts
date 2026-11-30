import type { BoxProps, TextProps } from "@seed-design/react";
import { providerColors } from "@/entities/session/config/providerColors";
import type { Provider } from "@/entities/session/model/session";
import { typography } from "@/shared/config/typography";

export interface LoginButtonStyle {
	button: Record<Provider, BoxProps>;
	iconBox: BoxProps;
	iconSize: Record<Provider, number>;
	label: Record<Provider, TextProps>;
}

const buttonShared: BoxProps = {
	position: "relative",
	display: "flex",
	alignItems: "center",
	justifyContent: "center",
	borderRadius: "r3",
};

const labelShared: TextProps = { ...typography.size16, fontWeight: "bold" };

// Box가 content-box이므로 구글은 테두리 1을 높이와 좌우 패딩에서 뺌
export const loginButtonStyles: LoginButtonStyle = {
	button: {
		GOOGLE: {
			...buttonShared,
			height: "50px",
			px: "47px",
			bg: providerColors.GOOGLE.background,
			borderWidth: 1,
			borderColor: providerColors.GOOGLE.border,
		},
	},
	iconBox: {
		position: "absolute",
		top: 0,
		bottom: 0,
		left: "16px",
		display: "flex",
		alignItems: "center",
		justifyContent: "center",
		width: "24px",
	},
	iconSize: { GOOGLE: 20 },
	label: {
		GOOGLE: { ...labelShared, color: providerColors.GOOGLE.text },
	},
};
