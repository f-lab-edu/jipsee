import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import BaseMonthNotice from "@/widgets/searchGuide/ui/BaseMonthNotice";
import SearchGuide from "@/widgets/searchGuide/ui/SearchGuide";

const baseMonthLine = "2026년 9월 실거래 정보까지 수집되어 있어요";
const missingLine = "최근 1~2개월 거래는 일부 빠져 있을 수 있어요";

describe("SearchGuide", () => {
	it.each(["search-guide-mobile", "search-guide-desktop"])(
		"기준 월이 있으면 %s에 기준 월 줄과 일부 누락 줄을 출력함",
		(testId) => {
			render(<SearchGuide baseMonth={{ year: 2026, month: 9 }} />);

			const text = screen.getByTestId(testId).textContent;

			expect(text).toContain(baseMonthLine);
			expect(text).toContain(missingLine);
		},
	);

	it.each(["search-guide-mobile", "search-guide-desktop"])(
		"기준 월이 없으면 %s에 기준 월 줄은 숨기고 일부 누락 줄만 출력함",
		(testId) => {
			render(<SearchGuide baseMonth={null} />);

			const text = screen.getByTestId(testId).textContent;

			expect(text).not.toContain("실거래 정보까지");
			expect(text).toContain(missingLine);
		},
	);
});

describe("BaseMonthNotice", () => {
	it.each(["notice-mobile", "notice-desktop"])(
		"기준 월이 있으면 %s에 기준 월 줄과 일부 누락 줄을 출력함",
		(testId) => {
			render(
				<BaseMonthNotice
					testId="notice"
					baseMonth={{ year: 2026, month: 9 }}
				/>,
			);

			const text = screen.getByTestId(testId).textContent;

			expect(text).toContain(baseMonthLine);
			expect(text).toContain(missingLine);
		},
	);

	it.each(["notice-mobile", "notice-desktop"])(
		"기준 월이 없으면 %s에 기준 월 줄은 숨기고 일부 누락 줄만 출력함",
		(testId) => {
			render(<BaseMonthNotice testId="notice" baseMonth={null} />);

			const text = screen.getByTestId(testId).textContent;

			expect(text).not.toContain("실거래 정보까지");
			expect(text).toContain(missingLine);
		},
	);
});
