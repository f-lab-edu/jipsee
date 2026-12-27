import type {
	BoxProps,
	GridProps,
	IconProps,
	TextProps,
	VStackProps,
} from "@seed-design/react";
import { columnWidth } from "@/shared/config/columnWidth";
import { typography } from "@/shared/config/typography";
import { defineResponsiveStyles } from "@/shared/lib/defineResponsiveStyles";

export interface PolicyScreenStyle {
	main: VStackProps;
	mobileBody: VStackProps;
	mobileTitle: TextProps;
	desktopBody: VStackProps;
	desktopColumn: VStackProps;
	desktopTitle: TextProps;
	desktopCard: VStackProps;
}

export interface PolicyContentStyle {
	draftNotice: BoxProps;
	draftNoticeIconCell: BoxProps;
	draftNoticeIcon: Omit<IconProps, "svg">;
	draftNoticeText: TextProps;
	effectiveDate: TextProps;
	effectiveDateBox: BoxProps;
	previousLink: BoxProps;
	previousLinkText: TextProps;
	previousLinkIcon: Omit<IconProps, "svg">;
	toc: BoxProps;
	tocList: GridProps;
	tocLink: BoxProps;
	tocNumberCell: BoxProps;
	tocNumber: TextProps;
	tocTitle: TextProps;
	clauses: VStackProps;
	clause: VStackProps;
	clauseTitle: TextProps;
	clauseBlocks: VStackProps;
	paragraph: TextProps;
	list: VStackProps;
	listItem: BoxProps;
	listItemText: TextProps;
	rowsGroup: VStackProps;
	rowsHeading: TextProps;
	rowsCard: BoxProps;
	row: GridProps;
	dividedRow: GridProps;
	rowLabel: TextProps;
	rowValue: TextProps;
	tableCards: VStackProps;
	tableWrapper: BoxProps;
	table: BoxProps;
	tableHeadRow: BoxProps;
	tableHeadCell: BoxProps;
	tableHeadText: TextProps;
	tableRow: BoxProps;
	tableRowHeadCell: BoxProps;
	tableRowHeadText: TextProps;
	tableCell: BoxProps;
	tableCellText: TextProps;
	addendum: TextProps;
	addendumBox: BoxProps;
}

export const policyScreenStyles: PolicyScreenStyle = {
	main: { flexGrow: 1 },
	mobileBody: {
		flexGrow: 1,
		pt: "x5",
		px: "spacingX.globalGutter",
		pb: "x12",
		bg: "bg.layerDefault",
	},
	mobileTitle: {
		...typography.size22,
		fontWeight: "bold",
		color: "fg.neutral",
	},
	desktopBody: {
		flexGrow: 1,
		alignItems: "center",
		pt: "x10",
		px: "x6",
		pb: "80px",
	},
	desktopColumn: { width: columnWidth.wide, gap: "x4" },
	desktopTitle: {
		...typography.size26,
		fontWeight: "bold",
		color: "fg.neutral",
	},
	desktopCard: {
		p: "x10",
		bg: "bg.layerDefault",
		borderRadius: "r5",
		borderWidth: 1,
		borderColor: "stroke.neutralMuted",
	},
};

// 라벨 글자 굵기 600은 Seed fontWeight에 없어 bold로 씀
export const policyContentStyles = defineResponsiveStyles<PolicyContentStyle>({
	mobile: {
		draftNotice: {
			display: "flex",
			alignItems: "flex-start",
			gap: "x2_5",
			mt: "x4",
			px: "x4",
			py: "x3",
			borderWidth: 1,
			borderColor: "stroke.brandSolid",
			borderRadius: "r3",
			bg: "bg.informativeWeak",
		},
		draftNoticeIconCell: { display: "flex", flexShrink: 0, mt: "1px" },
		draftNoticeIcon: { size: "20px", color: "fg.brand" },
		draftNoticeText: {
			...typography.size14LineHeight21,
			fontWeight: "medium",
			color: "fg.neutral",
		},
		effectiveDate: { ...typography.size14, color: "fg.neutralMuted" },
		effectiveDateBox: {
			display: "flex",
			alignItems: "center",
			justifyContent: "space-between",
			gap: "x3",
			mt: "x5",
		},
		previousLink: {
			display: "flex",
			alignItems: "center",
			flexShrink: 0,
			gap: "x0_5",
			minHeight: "44px",
			pl: "x3",
		},
		previousLinkText: {
			...typography.size14,
			fontWeight: "bold",
			color: "fg.brand",
		},
		previousLinkIcon: { size: "16px", color: "fg.brand" },
		toc: {
			mt: "x3",
			p: "x1",
			borderWidth: 1,
			borderColor: "stroke.neutralWeak",
			borderRadius: "r4",
			bg: "bg.neutralWeak",
		},
		tocList: { columns: 1, className: "policy-toc-list" },
		tocLink: {
			display: "flex",
			alignItems: "center",
			gap: "x1_5",
			minHeight: "44px",
			px: "x3",
		},
		tocNumberCell: { minWidth: "24px" },
		tocNumber: {
			...typography.size15,
			fontWeight: "bold",
			color: "fg.brand",
		},
		tocTitle: { ...typography.size15, color: "fg.neutral" },
		clauses: {},
		clause: {
			gap: "x3",
			mt: "x7",
			pt: "x7",
			borderTopWidth: 1,
			borderColor: "stroke.neutralMuted",
			// 조항 제목이 고정 헤더에 가리지 않도록 위쪽 스크롤 여백을 theme.css가 정함
			className: "policy-clause",
		},
		clauseTitle: {
			...typography.size17LineHeight24,
			fontWeight: "bold",
			color: "fg.neutral",
		},
		clauseBlocks: { gap: "x3" },
		paragraph: { ...typography.size15LineHeight25, color: "fg.neutral" },
		list: { gap: "x1_5", pl: "x5", className: "policy-list" },
		listItem: { pl: "x0_5" },
		listItemText: { ...typography.size15LineHeight25, color: "fg.neutral" },
		rowsGroup: { gap: "x2" },
		rowsHeading: {
			...typography.size15,
			fontWeight: "bold",
			color: "fg.neutral",
		},
		rowsCard: {
			borderWidth: 1,
			borderColor: "stroke.neutralWeak",
			borderRadius: "r3",
			overflowX: "hidden",
			overflowY: "hidden",
		},
		row: { columns: 1, gap: "x0_5", px: "x4", py: "x3" },
		dividedRow: {
			columns: 1,
			gap: "x0_5",
			px: "x4",
			py: "x3",
			borderTopWidth: 1,
			borderColor: "stroke.neutralMuted",
		},
		rowLabel: {
			...typography.size13,
			fontWeight: "bold",
			color: "fg.neutralMuted",
		},
		rowValue: { ...typography.size14LineHeight22, color: "fg.neutral" },
		tableCards: { gap: "x5" },
		tableWrapper: {},
		table: {},
		tableHeadRow: {},
		tableHeadCell: {},
		tableHeadText: {},
		tableRow: {},
		tableRowHeadCell: {},
		tableRowHeadText: {},
		tableCell: {},
		tableCellText: {},
		addendum: { ...typography.size14LineHeight22, color: "fg.neutralMuted" },
		addendumBox: { mt: "x7" },
	},
	desktop: {
		draftNotice: {
			display: "flex",
			alignItems: "flex-start",
			gap: "x2_5",
			px: "x4",
			py: "x3",
			borderWidth: 1,
			borderColor: "stroke.brandSolid",
			borderRadius: "r3",
			bg: "bg.informativeWeak",
		},
		draftNoticeIconCell: { display: "flex", flexShrink: 0, mt: "1px" },
		draftNoticeIcon: { size: "20px", color: "fg.brand" },
		draftNoticeText: {
			...typography.size15LineHeight23,
			fontWeight: "medium",
			color: "fg.neutral",
		},
		effectiveDate: { ...typography.size14, color: "fg.neutralMuted" },
		effectiveDateBox: {
			display: "flex",
			alignItems: "center",
			justifyContent: "space-between",
			gap: "x3",
		},
		previousLink: {
			display: "flex",
			alignItems: "center",
			flexShrink: 0,
			gap: "x0_5",
			minHeight: "44px",
			pl: "x3",
		},
		previousLinkText: {
			...typography.size14,
			fontWeight: "bold",
			color: "fg.brand",
		},
		previousLinkIcon: { size: "16px", color: "fg.brand" },
		toc: {
			mt: "x4",
			p: "x2",
			borderWidth: 1,
			borderColor: "stroke.neutralWeak",
			borderRadius: "r4",
			bg: "bg.neutralWeak",
		},
		tocList: {
			columns: 2,
			autoFlow: "column",
			className: "policy-toc-list policy-toc-list--columns",
		},
		tocLink: {
			display: "flex",
			alignItems: "center",
			gap: "x1_5",
			minHeight: "44px",
			px: "x3",
		},
		tocNumberCell: { minWidth: "24px" },
		tocNumber: {
			...typography.size15,
			fontWeight: "bold",
			color: "fg.brand",
		},
		tocTitle: { ...typography.size15, color: "fg.neutral" },
		clauses: {},
		clause: {
			gap: "x3_5",
			mt: "x9",
			pt: "x8",
			borderTopWidth: 1,
			borderColor: "stroke.neutralMuted",
			className: "policy-clause",
		},
		clauseTitle: {
			...typography.size18,
			fontWeight: "bold",
			color: "fg.neutral",
		},
		clauseBlocks: { gap: "x3_5" },
		paragraph: { ...typography.size16LineHeight27, color: "fg.neutral" },
		list: { gap: "x1_5", pl: "x5", className: "policy-list" },
		listItem: { pl: "x0_5" },
		listItemText: { ...typography.size16LineHeight27, color: "fg.neutral" },
		rowsGroup: { gap: "x2" },
		rowsHeading: {
			...typography.size15,
			fontWeight: "bold",
			color: "fg.neutral",
		},
		rowsCard: {
			borderWidth: 1,
			borderColor: "stroke.neutralWeak",
			borderRadius: "r3",
			overflowX: "hidden",
			overflowY: "hidden",
		},
		row: {
			columns: "160px minmax(0, 1fr)",
			gap: "x4",
			px: "x4",
			py: "x3",
		},
		dividedRow: {
			columns: "160px minmax(0, 1fr)",
			gap: "x4",
			px: "x4",
			py: "x3",
			borderTopWidth: 1,
			borderColor: "stroke.neutralMuted",
		},
		rowLabel: {
			...typography.size14LineHeight24,
			fontWeight: "bold",
			color: "fg.neutralMuted",
		},
		rowValue: { ...typography.size15LineHeight24, color: "fg.neutral" },
		tableCards: { gap: "x5" },
		tableWrapper: {
			borderWidth: 1,
			borderColor: "stroke.neutralWeak",
			borderRadius: "r3",
			overflowX: "auto",
		},
		table: { width: "full", className: "policy-table" },
		tableHeadRow: { bg: "bg.neutralWeak" },
		tableHeadCell: { px: "x3", py: "x2_5" },
		tableHeadText: {
			...typography.size14,
			fontWeight: "bold",
			color: "fg.neutralMuted",
		},
		tableRow: { borderTopWidth: 1, borderColor: "stroke.neutralMuted" },
		tableRowHeadCell: { p: "x3" },
		tableRowHeadText: {
			...typography.size14LineHeight22,
			fontWeight: "bold",
			color: "fg.neutral",
		},
		tableCell: { p: "x3" },
		tableCellText: { ...typography.size14LineHeight22, color: "fg.neutral" },
		addendum: { ...typography.size14LineHeight22, color: "fg.neutralMuted" },
		addendumBox: { mt: "x9" },
	},
});
