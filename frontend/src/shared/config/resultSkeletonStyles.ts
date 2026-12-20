import type { SkeletonProps, VStackProps } from "@seed-design/react";

export interface ResultSkeletonStyle {
	container: VStackProps;
	row: SkeletonProps;
}

export const resultSkeletonRowKeys = [
	"first",
	"second",
	"third",
	"fourth",
	"fifth",
];

export const resultSkeletonStyles: ResultSkeletonStyle = {
	container: { gap: "x3", width: "full" },
	row: { width: "full", height: "x16", radius: "16" },
};
