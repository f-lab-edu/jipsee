import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import SearchForm from "@/features/searchBuildings/ui/SearchForm";

function submitWith(value: string) {
	render(<SearchForm defaultValue="" variant="intro" invalid={false} />);

	fireEvent.change(screen.getByLabelText("건물 검색"), {
		target: { value },
	});

	return fireEvent.submit(screen.getByRole("search"));
}

describe("SearchForm", () => {
	it("검색어가 비어 있으면 제출하지 않음", () => {
		expect(submitWith("")).toBe(false);
	});

	it("공백만 입력하고 제출하면 제출하지 않음", () => {
		expect(submitWith("   ")).toBe(false);
	});

	it("검색어를 입력하고 제출하면 제출을 막지 않음", () => {
		expect(submitWith("망원동")).toBe(true);
	});

	it("검색어가 2자 미만이라고 알리면 검색창 아래에 안내 문구를 표시함", () => {
		render(<SearchForm defaultValue="망" variant="intro" invalid />);

		expect(
			screen.getAllByText("검색어를 2자 이상 입력해 주세요").length,
		).toBeGreaterThan(0);
	});

	it("검색어가 2자 이상이면 안내 문구를 표시하지 않음", () => {
		render(
			<SearchForm defaultValue="망원동" variant="intro" invalid={false} />,
		);

		expect(screen.queryByText("검색어를 2자 이상 입력해 주세요")).toBeNull();
	});
});
