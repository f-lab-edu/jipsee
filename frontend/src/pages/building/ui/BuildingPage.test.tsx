import { render, screen, within } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import BuildingPage from "@/pages/building/ui/BuildingPage";

vi.mock("next/navigation", () => ({
	useRouter: () => ({ push: vi.fn(), refresh: vi.fn(), back: vi.fn() }),
	usePathname: () => "/buildings/11440-망원동-12-3",
	notFound: () => {
		throw new Error("NEXT_NOT_FOUND");
	},
}));

vi.stubGlobal(
	"ResizeObserver",
	class {
		observe() {}
		unobserve() {}
		disconnect() {}
	},
);

const buildingId = "11440-망원동-12-3";
const condition = { period: 12, type: "jeonse" } as const;
const detail = {
	id: buildingId,
	name: "망원빌라",
	address: "마포구 망원동 12-3",
	deals: [],
};
const nearby = {
	deals: [
		{
			id: 1,
			type: "jeonse",
			buildingName: "한강빌라",
			month: { year: 2026, month: 7 },
			contract: "new",
			exclusiveArea: 40,
			amount: 24000,
			monthlyRent: null,
		},
	],
	hasNext: false,
	totalCount: 1,
};

function stubBackend(handlers: {
	detail: () => Response;
	nearby: () => Response;
}) {
	vi.stubGlobal(
		"fetch",
		vi.fn(async (input: Request | string | URL) => {
			const url = String(input instanceof Request ? input.url : input);

			if (url.includes("/nearby-deals")) {
				return handlers.nearby();
			}

			if (url.includes("/data-sources")) {
				return Response.json({
					data: [
						{ source: "RENT_DEAL", baseMonth: { year: 2026, month: 9 } },
						{ source: "SALE_DEAL", baseMonth: { year: 2026, month: 9 } },
					],
				});
			}

			return handlers.detail();
		}),
	);
}

async function renderPage() {
	render(await BuildingPage({ buildingId, condition, session: null }));
}

describe("BuildingPage", () => {
	beforeEach(() => {
		vi.stubEnv("API_URL", "http://backend.test/");
	});

	afterEach(() => {
		vi.unstubAllEnvs();
	});

	it("건물 상세가 429이면 본문만 요청 제한 안내로 바꾸고 헤더와 푸터는 유지함", async () => {
		stubBackend({
			detail: () => new Response(null, { status: 429 }),
			nearby: () => Response.json({ data: nearby }),
		});

		await renderPage();

		const panel = within(screen.getByTestId("partial-status-mobile"));

		expect(panel.getByRole("alert").textContent).toBe(
			"요청이 많아요. 잠시 후 다시 시도해 주세요",
		);
		expect(panel.getByRole("button", { name: "다시 시도" })).toBeTruthy();
		expect(screen.queryByRole("link", { name: "홈으로 가기" })).toBeNull();
		expect(screen.queryByRole("button", { name: "홈으로 가기" })).toBeNull();
		expect(
			screen.getAllByRole("link", { name: "집씨 홈" }).length,
		).toBeGreaterThan(0);
		expect(
			screen.getAllByRole("link", { name: "데이터 출처" }).length,
		).toBeGreaterThan(0);
	});

	it.each([429, 500])(
		"주변 거래 조회가 %s이면 건물 상세는 그대로 두고 주변 거래 영역만 오류와 다시 시도로 바꿈",
		async (status) => {
			stubBackend({
				detail: () => Response.json({ data: detail }),
				nearby: () => Response.json({}, { status }),
			});

			await renderPage();

			const section = within(screen.getByTestId("building-body-mobile"));
			const nearbySection = within(
				document.querySelector<HTMLElement>(
					'[data-area="nearby-deals-mobile"]',
				) as HTMLElement,
			);

			expect(
				within(nearbySection.getByRole("alert")).getByText(
					"일시적인 오류가 발생했어요",
				),
			).toBeTruthy();
			expect(
				nearbySection.getByRole("button", { name: "다시 시도" }),
			).toBeTruthy();
			expect(section.getByRole("heading", { name: "거래 이력" })).toBeTruthy();
			expect(
				screen.getAllByRole("heading", { name: "망원빌라" }).length,
			).toBeGreaterThan(0);
		},
	);

	it("주변 거래 조회가 성공하면 조건에 맞는 거래 건수를 출력함", async () => {
		stubBackend({
			detail: () => Response.json({ data: detail }),
			nearby: () => Response.json({ data: nearby }),
		});

		await renderPage();

		expect(screen.getAllByText("1건").length).toBeGreaterThan(0);
		expect(screen.queryByRole("alert")).toBeNull();
	});
});
