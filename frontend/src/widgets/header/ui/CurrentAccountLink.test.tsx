import { render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import CurrentAccountLink from "@/widgets/header/ui/CurrentAccountLink";

const navigation = vi.hoisted(() => ({ pathname: "/", search: "" }));

vi.mock("next/navigation", () => ({
	usePathname: () => navigation.pathname,
	useSearchParams: () => new URLSearchParams(navigation.search),
}));

vi.stubGlobal(
	"ResizeObserver",
	class {
		observe() {}
		unobserve() {}
		disconnect() {}
	},
);

function renderAt(pathname: string, search: string, currentPath: string) {
	navigation.pathname = pathname;
	navigation.search = search;
	render(<CurrentAccountLink session={null} currentPath={currentPath} />);

	return screen.getByRole("link", { name: "로그인" }).getAttribute("href");
}

describe("CurrentAccountLink", () => {
	it("건물 상세에서는 한글 건물 id와 거래 이력 필터, 주변 전월세 조건 쿼리를 로그인 복귀 주소에 담음", () => {
		const path = "/buildings/11440-%EB%A7%9D%EC%9B%90%EB%8F%99-12-3";

		expect(
			renderAt(
				path,
				"dealFrom=2024-03&dealTypes=sale&period=6&type=jeonse",
				path,
			),
		).toBe(
			`/login?next=${encodeURIComponent(`${path}?dealFrom=2024-03&dealTypes=sale&period=6&type=jeonse`)}`,
		);
	});

	it("오류 화면과 없는 화면처럼 화면 경로와 현재 경로가 다르면 홈을 복귀 주소로 담음", () => {
		expect(renderAt("/buildings/없는-건물", "a=1", "/")).toBe(
			"/login?next=%2F",
		);
	});
});
