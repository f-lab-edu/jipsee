// 백엔드가 실패하거나 요청을 제한할 때 건물 상세의 부분 오류 화면 UI TC
// 기대값: 화면 기획서 5절 공통의 오류와 요청 제한(429) 행. 주변 전월세 거래 조회가 실패하면 제목과 필터는 남고 그 아래만 오류로 바뀜. 건물 상세가 429이면 본문만 요청 제한 안내로 바뀜
// 서버가 백엔드를 부르므로 page.route로 가로챌 수 없어 가짜 백엔드(support/stubBackend.ts)를 쓰고, 개발 서버의 API_URL이 가짜 백엔드를 가리켜야 함
// 실행: API_URL=http://localhost:8080 pnpm dev를 띄우고 TC_API_STUB=on pnpm exec playwright test e2e/backendFailure.spec.ts. 목업 모드(API_URL 없음)에서는 건너뜀

import { expect } from "@playwright/test";
import { caseId } from "./support/caseId";
import { gotoAndSettle } from "./support/gotoAndSettle";
import {
	API_STUB_MODE,
	API_STUB_SKIP_REASON,
	STUB_ON,
	STUB_SKIP_REASON,
	setStubBuildingMode,
} from "./support/stubBackend";
import { test } from "./support/test";
import { DESKTOP, MOBILE } from "./support/viewports";

const SCREENS = [
	{ label: "모바일", viewport: MOBILE, layout: "mobile" },
	{ label: "데스크톱", viewport: DESKTOP, layout: "desktop" },
] as const;
// 테스트마다 다른 건물 id를 써서 병렬로 돌아도 가짜 백엔드의 설정이 섞이지 않음
let serial = 0;
function nextStubId() {
	serial += 1;
	return `stub-${process.pid}-${serial}`;
}
const NEARBY_TITLE = "주변 전월세 거래";

for (const { label, viewport, layout } of SCREENS) {
	test.describe(`${label} ${viewport.width}x${viewport.height} 주변 거래 조회 실패`, () => {
		test.use({ viewport, colorScheme: "light" });
		test.skip(!API_STUB_MODE(), API_STUB_SKIP_REASON);

		test.beforeEach(() => {
			test.skip(!STUB_ON(), STUB_SKIP_REASON);
		});

		for (const mode of ["nearbyFailed", "nearbyRateLimited"] as const) {
			test(`${caseId("E6", 1)} ${label} ${mode}이면 주변 거래 영역의 제목과 필터는 남고 그 아래가 "일시적인 오류가 발생했어요"와 다시 시도로 바뀜`, async ({
				page,
			}) => {
				const id = nextStubId();
				await setStubBuildingMode(id, mode);
				await gotoAndSettle(page, `/buildings/${id}`);
				const section = page.getByRole("region", { name: NEARBY_TITLE });
				await expect(
					section.getByRole("heading", { name: NEARBY_TITLE }),
				).toBeVisible();
				await expect(
					section.getByRole("combobox", { name: "기간" }),
				).toBeVisible();
				await expect(
					section.getByRole("combobox", { name: "유형" }),
				).toBeVisible();
				await expect(section.getByRole("alert")).toHaveText(
					"일시적인 오류가 발생했어요",
				);
				await expect(
					section.getByRole("button", { name: "다시 시도" }),
				).toBeVisible();
				await expect(section.getByText(/조건에 맞는 거래/)).toHaveCount(0);
				await expect(
					section.getByRole("button", { name: "더 보기" }),
				).toHaveCount(0);
				// 건물 상세의 나머지는 그대로임
				await expect(page.getByRole("heading", { level: 1 })).toHaveText(
					"스텁빌라",
				);
				await expect(page.getByTestId(`header-${layout}`)).toBeVisible();
				await expect(page.getByTestId(`footer-${layout}`)).toBeVisible();
			});
		}

		test(`${caseId("E6", 2)} ${label} 백엔드가 되살아난 뒤 다시 시도를 누르면 주변 거래 목록이 나옴`, async ({
			page,
		}) => {
			const id = nextStubId();
			await setStubBuildingMode(id, "nearbyFailed");
			await gotoAndSettle(page, `/buildings/${id}`);
			const section = page.getByRole("region", { name: NEARBY_TITLE });
			await expect(section.getByRole("alert")).toBeVisible();
			await setStubBuildingMode(id, "ok");
			await section.getByRole("button", { name: "다시 시도" }).click();
			await expect(
				section.getByText("조건에 맞는 거래 1건을 찾았어요"),
			).toBeVisible();
			await expect(section.getByRole("alert")).toHaveCount(0);
		});
	});

	test.describe(`${label} ${viewport.width}x${viewport.height} 건물 상세 요청 제한(백엔드 429)`, () => {
		test.use({ viewport, colorScheme: "light" });
		test.skip(!API_STUB_MODE(), API_STUB_SKIP_REASON);

		test.beforeEach(() => {
			test.skip(!STUB_ON(), STUB_SKIP_REASON);
		});

		test(`${caseId("E6", 3)} ${label} 백엔드가 429를 주면 본문만 "요청이 많아요."와 "잠시 후 다시 시도해 주세요" 안내로 바뀌고 다시 시도만 있으며 헤더와 푸터는 남음`, async ({
			page,
		}) => {
			const id = nextStubId();
			await setStubBuildingMode(id, "detailRateLimited");
			expect(await gotoAndSettle(page, `/buildings/${id}`)).toBe(200);
			const partial = page.getByTestId(`partial-status-${layout}`);
			await expect(partial.getByRole("alert")).toContainText("요청이 많아요.");
			await expect(partial.getByRole("alert")).toContainText(
				"잠시 후 다시 시도해 주세요",
			);
			await expect(
				partial.getByRole("button", { name: "다시 시도" }),
			).toBeVisible();
			await expect(
				partial.getByRole("link", { name: "홈으로 가기" }),
			).toHaveCount(0);
			await expect(page.getByTestId(`header-${layout}`)).toBeVisible();
			await expect(page.getByTestId(`footer-${layout}`)).toBeVisible();
			await expect(page.getByRole("heading", { level: 1 })).toHaveCount(0);
		});

		test(`${caseId("E6", 4)} ${label} 백엔드가 되살아난 뒤 다시 시도를 누르면 건물 상세가 나옴`, async ({
			page,
		}) => {
			const id = nextStubId();
			await setStubBuildingMode(id, "detailRateLimited");
			await gotoAndSettle(page, `/buildings/${id}`);
			const partial = page.getByTestId(`partial-status-${layout}`);
			await setStubBuildingMode(id, "ok");
			await partial.getByRole("button", { name: "다시 시도" }).click();
			await expect(page.getByRole("heading", { level: 1 })).toHaveText(
				"스텁빌라",
			);
		});
	});
}
