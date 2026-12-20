import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import LoadMoreArea from "@/features/loadMoreBuildings/ui/LoadMoreArea";

function renderArea(status: "error" | "tooManyRequests") {
	render(
		<LoadMoreArea
			variant="mobile"
			hasNext
			status={status}
			onLoadMore={() => {}}
		/>,
	);
}

describe("LoadMoreArea", () => {
	it("429이면 요청 제한 문구와 다시 시도만 표시함", () => {
		renderArea("tooManyRequests");

		expect(
			screen.getByText("요청이 많아요. 잠시 후 다시 시도해 주세요"),
		).toBeTruthy();
		expect(screen.getByRole("button", { name: "다시 시도" })).toBeTruthy();
		expect(screen.queryByText("홈으로 가기")).toBeNull();
	});

	it("429 이외의 실패이면 기존 오류 문구와 다시 시도를 표시함", () => {
		renderArea("error");

		expect(screen.getByText("일시적인 오류가 발생했어요")).toBeTruthy();
		expect(screen.getByRole("button", { name: "다시 시도" })).toBeTruthy();
	});
});
