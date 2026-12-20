import { describe, expect, it } from "vitest";
import { toChartTooltip } from "@/pages/building/lib/toChartTooltip";

describe("toChartTooltip", () => {
	it("계약 년월, 구분, 면적, 금액 값 4줄을 거래 목록과 같은 형식으로 반환함", () => {
		const lines = toChartTooltip({
			dealType: "jeonse",
			deal: {
				id: "jeonse-1",
				month: { year: 2024, month: 3 },
				type: "jeonse",
				contract: "new",
				exclusiveArea: 59.8,
				amount: 18000,
				monthlyRent: null,
				cancelled: false,
			},
		});

		expect(lines).toEqual(["2024.03", "신규 전세", "59.8㎡", "1억 8,000만원"]);
	});
});
