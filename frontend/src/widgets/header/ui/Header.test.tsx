import { render, screen, within } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import Header from "@/widgets/header/ui/Header";

vi.mock("next/navigation", () => ({
	usePathname: () => "/",
	useSearchParams: () => new URLSearchParams(),
}));

vi.stubGlobal(
	"ResizeObserver",
	class {
		observe() {}
		unobserve() {}
		disconnect() {}
	},
);

describe("Header", () => {
	it("모바일 헤더에 서비스 이름을 홈으로 가는 링크로 표시함", () => {
		render(<Header session={null} currentPath="/" />);

		expect(
			within(screen.getByTestId("header-mobile")).getByRole("link", {
				name: "집씨 홈",
			}),
		).toHaveProperty("pathname", "/");
	});

	it("데스크톱 헤더에도 같은 홈 링크를 표시함", () => {
		render(<Header session={null} currentPath="/" />);

		expect(
			within(screen.getByTestId("header-desktop")).getByRole("link", {
				name: "집씨 홈",
			}),
		).toHaveProperty("pathname", "/");
	});

	it("모바일 헤더에 뒤로 가기 요소는 로고 줄에, 둘째 줄 요소는 그 아래에 표시함", () => {
		render(
			<Header
				session={null}
				currentPath="/"
				mobileBack={<button type="button">뒤로</button>}
				mobileBottom={<p>둘째 줄</p>}
			/>,
		);

		const mobile = within(screen.getByTestId("header-mobile"));
		const back = mobile.getByRole("button", { name: "뒤로" });
		const logo = mobile.getByRole("link", { name: "집씨 홈" });
		const bottom = mobile.getByText("둘째 줄");

		expect(
			back.compareDocumentPosition(logo) & Node.DOCUMENT_POSITION_FOLLOWING,
		).toBeTruthy();
		expect(
			logo.compareDocumentPosition(bottom) & Node.DOCUMENT_POSITION_FOLLOWING,
		).toBeTruthy();
		expect(
			within(screen.getByTestId("header-desktop")).queryByText("뒤로"),
		).toBeNull();
	});

	it("데스크톱 헤더에 비로그인이면 로그인, 로그인이면 내 정보 링크를 표시함", () => {
		const { rerender } = render(<Header session={null} currentPath="/" />);
		const desktop = within(screen.getByTestId("header-desktop"));

		expect(desktop.getByRole("link", { name: "로그인" })).toBeTruthy();
		expect(desktop.queryByRole("link", { name: "내 정보" })).toBeNull();

		rerender(<Header session={{ provider: "GOOGLE" }} currentPath="/" />);

		expect(
			within(screen.getByTestId("header-desktop")).getByRole("link", {
				name: "내 정보",
			}),
		).toHaveProperty("pathname", "/me");
		expect(
			within(screen.getByTestId("header-desktop")).queryByRole("link", {
				name: "로그인",
			}),
		).toBeNull();
	});

	it("모바일 헤더에 비로그인이면 로고 줄 오른쪽 끝에 로그인 링크를 표시하고 로그인이면 계정 링크를 표시하지 않음", () => {
		const { rerender } = render(<Header session={null} currentPath="/" />);
		const mobile = within(screen.getByTestId("header-mobile"));
		const logo = mobile.getByRole("link", { name: "집씨 홈" });
		const login = mobile.getByRole("link", { name: "로그인" });

		expect(
			logo.compareDocumentPosition(login) & Node.DOCUMENT_POSITION_FOLLOWING,
		).toBeTruthy();

		rerender(<Header session={{ provider: "GOOGLE" }} currentPath="/" />);

		expect(
			within(screen.getByTestId("header-mobile")).queryByRole("link", {
				name: "로그인",
			}),
		).toBeNull();
		expect(
			within(screen.getByTestId("header-mobile")).queryByRole("link", {
				name: "내 정보",
			}),
		).toBeNull();
	});

	it("currentPath가 없는 로그인 화면 헤더에는 계정 링크를 표시하지 않음", () => {
		render(<Header session={null} />);

		expect(screen.queryByRole("link", { name: "로그인" })).toBeNull();
		expect(screen.queryByRole("link", { name: "내 정보" })).toBeNull();
	});
});
