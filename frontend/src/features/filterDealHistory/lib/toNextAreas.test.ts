import { describe, expect, it } from "vitest";
import { toNextAreas } from "@/features/filterDealHistory/lib/toNextAreas";

describe("toNextAreas", () => {
	it("전체가 선택된 상태에서 개별 면적을 고르면 전체를 해제하고 그 면적만 반환함", () => {
		expect(toNextAreas(["all"], ["all", "59.8"])).toEqual([59.8]);
	});

	it("개별 면적이 선택된 상태에서 전체를 고르면 빈 배열(전체)을 반환함", () => {
		expect(toNextAreas(["59.8", "84"], ["59.8", "84", "all"])).toEqual([]);
	});

	it("개별 면적을 모두 해제하면 빈 배열(전체)을 반환함", () => {
		expect(toNextAreas(["59.8"], [])).toEqual([]);
	});

	it("개별 면적을 하나 더 고르면 고른 면적을 모두 반환함", () => {
		expect(toNextAreas(["59.8"], ["59.8", "84"])).toEqual([59.8, 84]);
	});
});
