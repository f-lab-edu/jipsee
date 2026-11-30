import { render, screen, within } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import Footer from "@/widgets/footer/ui/Footer";

vi.mock("@/shared/config/phase2Routes", () => ({ phase2RoutesEnabled: false }));

describe("Footer 1단계", () => {
	it.each([["footer-mobile"], ["footer-desktop"]])(
		"%s에는 데이터 출처 링크만 표시함",
		(testId) => {
			render(<Footer />);

			const links = within(screen.getByTestId(testId)).getAllByRole("link");

			expect(
				links.map((link) => [link.textContent, link.getAttribute("href")]),
			).toEqual([["데이터 출처", "/policies/data-sources"]]);
		},
	);
});
