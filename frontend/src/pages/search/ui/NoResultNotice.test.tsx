import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import NoResultNotice from "@/pages/search/ui/NoResultNotice";

describe("NoResultNotice", () => {
	it("데스크톱은 연립, 다세대 건물을 찾을 수 없다는 제목과 아파트, 오피스텔은 제공하지 않는다는 설명을 출력함", () => {
		render(<NoResultNotice />);

		const text = screen.getByTestId("no-result-desktop").textContent;

		expect(text).toContain("해당 주소의 연립, 다세대 건물을 찾을 수 없어요");
		expect(text).toContain("아파트, 오피스텔은 제공하지 않아요");
	});

	it("모바일은 같은 문구를 두 줄로 나눠 출력함", () => {
		render(<NoResultNotice />);

		const text = screen.getByTestId("no-result-mobile").textContent;

		expect(text).toContain("해당 주소의 연립, 다세대 건물을");
		expect(text).toContain("찾을 수 없어요");
		expect(text).toContain("아파트, 오피스텔은 제공하지 않아요");
	});
});
