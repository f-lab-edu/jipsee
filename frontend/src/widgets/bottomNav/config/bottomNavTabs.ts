import { chatRoutesEnabled } from "@/shared/config/chatRoutes";
import { pageTitleCopy } from "@/shared/config/pageTitleCopy";
import { phase2RoutesEnabled } from "@/shared/config/phase2Routes";
import { paths } from "@/shared/routes/paths";
import type { BottomNavTab } from "@/widgets/bottomNav/model/bottomNavTab";

const allBottomNavTabs: readonly BottomNavTab[] = [
	{
		id: "home",
		label: "홈",
		path: paths.home,
		relatedPaths: [paths.search],
		relatedPrefixes: [`${paths.buildings}/`],
	},
	{
		id: "chat",
		label: pageTitleCopy.chat,
		path: paths.chat,
		relatedPaths: [],
		relatedPrefixes: [`${paths.chat}/`],
	},
	{
		id: "me",
		label: pageTitleCopy.me,
		path: paths.me,
		loggedOutLabel: pageTitleCopy.login,
		loggedOutPath: paths.loginWithNext(paths.me),
		relatedPaths: [],
		relatedPrefixes: [],
	},
];

const phase2Tabs: readonly BottomNavTab[] = phase2RoutesEnabled
	? allBottomNavTabs
	: allBottomNavTabs.filter((tab) => tab.id === "home");

export const bottomNavTabs: readonly BottomNavTab[] = chatRoutesEnabled
	? phase2Tabs
	: phase2Tabs.filter((tab) => tab.id !== "chat");
