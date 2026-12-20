import type { DataSourceResponse } from "@/entities/dataSource/api/dataSourceResponse";
import type { ApiResponse } from "@/shared/api/apiResponse";

// 백엔드 응답과 같은 형태
export const dataSourceBaseMonthsMock: ApiResponse<DataSourceResponse[]> = {
	data: [
		{ source: "RENT_DEAL", baseMonth: { year: 2026, month: 9 } },
		{ source: "SALE_DEAL", baseMonth: { year: 2026, month: 9 } },
		{ source: "LAW", baseMonth: { year: 2026, month: 9 } },
		{ source: "BUILDING_REGISTER", baseMonth: { year: 2026, month: 9 } },
	],
};
