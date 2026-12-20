import { describe, expect, it } from "vitest";
import { toLoginReturnPath } from "@/widgets/header/lib/toLoginReturnPath";

describe("toLoginReturnPath", () => {
	it("화면이 넘긴 경로와 현재 경로가 같으면 현재 경로와 현재 쿼리를 반환함", () => {
		expect(
			toLoginReturnPath(
				"/buildings/11440-%EB%A7%9D%EC%9B%90%EB%8F%99-12-3",
				"/buildings/11440-%EB%A7%9D%EC%9B%90%EB%8F%99-12-3",
				"dealFrom=2024-03&period=6",
			),
		).toBe(
			"/buildings/11440-%EB%A7%9D%EC%9B%90%EB%8F%99-12-3?dealFrom=2024-03&period=6",
		);
	});

	it("인코딩 방식이 달라도 디코딩한 경로가 같으면 현재 경로를 반환함", () => {
		expect(
			toLoginReturnPath(
				"/buildings/11440-%EB%A7%9D%EC%9B%90%EB%8F%99-12-3",
				"/buildings/11440-망원동-12-3",
				"type=jeonse",
			),
		).toBe("/buildings/11440-망원동-12-3?type=jeonse");
	});

	it("현재 쿼리가 없으면 현재 경로만 반환함", () => {
		expect(toLoginReturnPath("/search", "/search", "")).toBe("/search");
	});

	it("화면이 넘긴 경로와 현재 경로가 다르면 화면이 넘긴 경로를 반환함", () => {
		expect(toLoginReturnPath("/", "/buildings/없는-건물", "a=1")).toBe("/");
	});

	it("경로의 퍼센트 인코딩이 잘못되면 예외 없이 화면이 넘긴 경로를 반환함", () => {
		expect(toLoginReturnPath("/", "/%E0%A4%A", "a=1")).toBe("/");
	});

	it("훅 값이 null이면 화면이 넘긴 경로를 반환함", () => {
		expect(toLoginReturnPath("/search?keyword=노원", null, null)).toBe(
			"/search?keyword=노원",
		);
		expect(toLoginReturnPath("/search?keyword=노원", "/search", null)).toBe(
			"/search?keyword=노원",
		);
	});
});
