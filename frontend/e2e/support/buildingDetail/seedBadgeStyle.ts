import type { Page } from "@playwright/test";

type BadgeKind = "jeonse" | "wolse" | "sale";

const BADGE_COLOR_VARIABLES: Record<BadgeKind | "cancelled", string> = {
	jeonse: "--seed-color-fg-brand-contrast",
	wolse: "--seed-color-fg-positive-contrast",
	sale: "--seed-color-fg-warning-contrast",
	cancelled: "--seed-color-fg-critical",
};

async function resolveCssValue(page: Page, property: string, variable: string) {
	return page.evaluate(
		([name, value]) => {
			const probe = document.createElement("span");
			probe.style.setProperty(name, `var(${value})`);
			document.body.append(probe);
			const resolved = getComputedStyle(probe).getPropertyValue(name);
			probe.remove();
			return resolved;
		},
		[property, variable],
	);
}

export async function seedBadgeStyle(
	page: Page,
	kind: BadgeKind | "cancelled",
) {
	const weight =
		kind === "cancelled"
			? "--seed-font-weight-bold"
			: "--seed-font-weight-medium";
	const [color, fontSize, lineHeight, fontWeight] = await Promise.all([
		resolveCssValue(page, "color", BADGE_COLOR_VARIABLES[kind]),
		resolveCssValue(page, "font-size", "--seed-font-size-t1"),
		resolveCssValue(page, "line-height", "--seed-line-height-t1"),
		resolveCssValue(page, "font-weight", weight),
	]);
	return { color, fontSize, lineHeight, fontWeight };
}
