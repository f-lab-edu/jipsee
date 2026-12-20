import type { ChartDeal } from "@/pages/building/model/chartDeal";

export type ChartSeries = {
	dealType: ChartDeal["dealType"];
	line: ChartDeal[];
	points: ChartDeal[];
};
