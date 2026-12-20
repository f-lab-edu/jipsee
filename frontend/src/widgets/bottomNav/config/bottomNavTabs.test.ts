import { describe, expect, it } from "vitest";
import { bottomNavTabs } from "@/widgets/bottomNav/config/bottomNavTabs";

describe("bottomNavTabs", () => {
	it("집사 탭을 제외하고 홈 탭과 내 정보 탭만 순서대로 가짐", () => {
		expect(bottomNavTabs.map((tab) => tab.id)).toEqual(["home", "me"]);
	});
});
