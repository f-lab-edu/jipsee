package kr.jipsee.api.deal.controller;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import kr.jipsee.api.SecuredWebMvcTest;
import kr.jipsee.buildingregister.dto.BuildingRegisterInfo;
import kr.jipsee.deal.dto.BuildingInfo;
import kr.jipsee.deal.dto.BuildingKey;
import kr.jipsee.deal.dto.ContractType;
import kr.jipsee.deal.dto.DealGroupSearchPage;
import kr.jipsee.deal.dto.DealGroupSummary;
import kr.jipsee.deal.dto.DealType;
import kr.jipsee.deal.dto.GroupDeal;
import kr.jipsee.deal.dto.NearbyDealItem;
import kr.jipsee.deal.dto.NearbyDeals;
import kr.jipsee.deal.service.BuildingSearchService;
import kr.jipsee.deal.service.BuildingService;
import kr.jipsee.global.exception.BusinessException;
import kr.jipsee.global.exception.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SecuredWebMvcTest(BuildingController.class)
class BuildingControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    BuildingService buildingService;

    @MockitoBean
    BuildingSearchService buildingSearchService;

    private static BuildingInfo info(BuildingKey key, String name) {
        GroupDeal deal = new GroupDeal(
                7, YearMonth.of(2026, 9), DealType.JEONSE, null, new BigDecimal("59.99"), 30000, null, false);
        return new BuildingInfo(
                key, name, "마포구 " + key.legalDongName() + " " + key.lotNumber(), List.of(deal), List.of());
    }

    private static void assertBuildingNotFound(ResultActions result) throws Exception {
        result.andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("BUILDING_NOT_FOUND"));
    }

    @Nested
    @DisplayName("GET /buildings/{id}")
    class GetBuilding {

        @Test
        @DisplayName("응답의 id와 name은 문자열, 거래 id는 {type}-{id}, 숫자 필드는 숫자, cancelled는 boolean임")
        void 응답의_id와_name은_문자열_거래_id는_type_id_숫자_필드는_숫자_cancelled는_boolean임() throws Exception {
            // given
            BuildingKey key = new BuildingKey("11440", "망원동", "519");
            given(buildingService.find(key)).willReturn(info(key, "망원 OO빌라"));

            // when
            ResultActions result = mockMvc.perform(get("/buildings/{id}", "11440-망원동-519"));

            // then
            result.andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.id").value("11440-망원동-519"))
                    .andExpect(jsonPath("$.data.name").isString())
                    .andExpect(jsonPath("$.data.deals[0].id").value("jeonse-7"))
                    .andExpect(jsonPath("$.data.deals[0].amount").isNumber())
                    .andExpect(jsonPath("$.data.deals[0].exclusiveArea").isNumber())
                    .andExpect(jsonPath("$.data.deals[0].month.year").isNumber())
                    .andExpect(jsonPath("$.data.deals[0].month.month").isNumber())
                    .andExpect(jsonPath("$.data.deals[0].cancelled").isBoolean())
                    .andExpect(jsonPath("$.data.deals[0].type").value("jeonse"));
        }

        @Test
        @DisplayName("연결된 표제부가 있으면 register에 dongs만 담고 없으면 null임")
        void 연결된_표제부가_있으면_register에_dongs만_담고_없으면_null임() throws Exception {
            // given
            BuildingKey key = new BuildingKey("11440", "망원동", "519");
            BuildingKey other = new BuildingKey("11440", "망원동", "520");
            BuildingRegisterInfo dong = new BuildingRegisterInfo("101동", "20150101", 12, 5, 0, "철근콘크리트구조", 1, 8, "1");
            given(buildingService.find(key))
                    .willReturn(new BuildingInfo(key, "망원 OO빌라", "마포구 망원동 519", List.of(), List.of(dong)));
            given(buildingService.find(other)).willReturn(info(other, null));

            // when
            ResultActions linked = mockMvc.perform(get("/buildings/{id}", "11440-망원동-519"));
            ResultActions unlinked = mockMvc.perform(get("/buildings/{id}", "11440-망원동-520"));

            // then
            linked.andExpect(jsonPath("$.data.register.dongs[0].dongName").value("101동"))
                    .andExpect(
                            jsonPath("$.data.register.dongs[0].useApprovalDate").value("20150101"))
                    .andExpect(
                            jsonPath("$.data.register.dongs[0].householdCount").value(12))
                    .andExpect(jsonPath("$.data.register.dongs[0].aboveGroundFloorCount")
                            .value(5))
                    .andExpect(jsonPath("$.data.register.dongs[0].undergroundFloorCount")
                            .value(0))
                    .andExpect(
                            jsonPath("$.data.register.dongs[0].structureName").value("철근콘크리트구조"))
                    .andExpect(jsonPath("$.data.register.dongs[0].passengerElevatorCount")
                            .value(1))
                    .andExpect(jsonPath("$.data.register.dongs[0].indoorSelfPropelledParkingCount")
                            .value(8))
                    .andExpect(jsonPath("$.data.register.dongs[0].seismicDesignApplied")
                            .value("1"))
                    .andExpect(jsonPath("$.data.register.baseMonth").doesNotExist());
            unlinked.andExpect(jsonPath("$.data.register").value(nullValue()));
        }

        @Test
        @DisplayName("원본 id가 같은 전월세 거래와 매매 거래는 서로 다른 id를 가짐")
        void 원본_id가_같은_전월세_거래와_매매_거래는_서로_다른_id를_가짐() throws Exception {
            // given
            BuildingKey key = new BuildingKey("11440", "망원동", "519");
            GroupDeal rent = new GroupDeal(
                    7, YearMonth.of(2026, 9), DealType.WOLSE, null, new BigDecimal("59.99"), 1000, 50, false);
            GroupDeal sale = new GroupDeal(
                    7, YearMonth.of(2026, 9), DealType.SALE, null, new BigDecimal("59.99"), 90000, null, false);
            given(buildingService.find(key))
                    .willReturn(new BuildingInfo(key, "망원 OO빌라", "마포구 망원동 519", List.of(rent, sale), List.of()));

            // when
            ResultActions result = mockMvc.perform(get("/buildings/{id}", "11440-망원동-519"));

            // then
            result.andExpect(jsonPath("$.data.deals[0].id").value("wolse-7"))
                    .andExpect(jsonPath("$.data.deals[1].id").value("sale-7"));
        }

        @Test
        @DisplayName("null 필드도 키를 유지함")
        void null_필드도_키를_유지함() throws Exception {
            // given
            BuildingKey key = new BuildingKey("11440", "망원동", "519");
            given(buildingService.find(key)).willReturn(info(key, null));

            // when
            ResultActions result = mockMvc.perform(get("/buildings/{id}", "11440-망원동-519"));

            // then
            result.andExpect(jsonPath("$.data.name").value(nullValue()))
                    .andExpect(jsonPath("$.data.deals[0].contract").value(nullValue()))
                    .andExpect(jsonPath("$.data.deals[0].monthlyRent").value(nullValue()));
        }

        @Test
        @DisplayName("id 형식이 맞지 않으면 404를 반환함")
        void id_형식이_맞지_않으면_404를_반환함() throws Exception {
            // when
            ResultActions result = mockMvc.perform(get("/buildings/{id}", "abc"));

            // then
            assertBuildingNotFound(result);
        }

        @Test
        @DisplayName("서비스가 BUILDING_NOT_FOUND를 던지면 404를 반환함")
        void 서비스가_BUILDING_NOT_FOUND를_던지면_404를_반환함() throws Exception {
            // given
            BuildingKey key = new BuildingKey("11440", "망원동", "519");
            given(buildingService.find(key)).willThrow(new BusinessException(ErrorCode.BUILDING_NOT_FOUND));

            // when
            ResultActions result = mockMvc.perform(get("/buildings/{id}", "11440-망원동-519"));

            // then
            assertBuildingNotFound(result);
        }
    }

    @Nested
    @DisplayName("GET /buildings/{id}/nearby-deals")
    class GetNearbyDeals {

        private static final BuildingKey KEY = new BuildingKey("11440", "망원동", "519");
        private static final String ID = "11440-망원동-519";

        private NearbyDeals nearby(ContractType contract, Integer monthlyRent) {
            NearbyDealItem item = new NearbyDealItem(
                    5,
                    "11440-망원동-600",
                    DealType.JEONSE,
                    "망원 OO빌라",
                    YearMonth.of(2026, 9),
                    contract,
                    new BigDecimal("59.99"),
                    30000,
                    monthlyRent);
            return new NearbyDeals(List.of(item), true, 45);
        }

        private void givenAnyRequest() {
            given(buildingService.findNearbyDeals(any(), anyInt(), anyBoolean(), anyInt()))
                    .willReturn(nearby(null, null));
        }

        private void assertInvalidRequest(ResultActions result) throws Exception {
            result.andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }

        @Test
        @DisplayName("쿼리가 없으면 period 12, jeonse, page 0 기준으로 조회함")
        void 쿼리가_없으면_period_12_jeonse_page_0_기준으로_조회함() throws Exception {
            // given
            given(buildingService.findNearbyDeals(KEY, 12, true, 0)).willReturn(nearby(null, null));

            // when
            ResultActions result = mockMvc.perform(get("/buildings/{id}/nearby-deals", ID));

            // then
            result.andExpect(status().isOk());
        }

        @Test
        @DisplayName("값이 빈 쿼리도 기본값으로 조회하고 400이 아님")
        void 값이_빈_쿼리도_기본값으로_조회하고_400이_아님() throws Exception {
            // given
            given(buildingService.findNearbyDeals(KEY, 12, true, 0)).willReturn(nearby(null, null));

            // when
            ResultActions result = mockMvc.perform(get("/buildings/{id}/nearby-deals", ID)
                    .param("period", "")
                    .param("type", "")
                    .param("page", ""));

            // then
            result.andExpect(status().isOk());
        }

        @Test
        @DisplayName("period 24, wolse, page 2 기준으로 조회함")
        void period_24_wolse_page_2_기준으로_조회함() throws Exception {
            // given
            given(buildingService.findNearbyDeals(KEY, 24, false, 2)).willReturn(nearby(null, 50));

            // when
            ResultActions result = mockMvc.perform(get("/buildings/{id}/nearby-deals", ID)
                    .param("period", "24")
                    .param("type", "wolse")
                    .param("page", "2"));

            // then
            result.andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.deals[0].monthlyRent").value(50));
        }

        @Test
        @DisplayName("응답의 숫자 필드는 숫자, hasNext는 boolean, buildingName은 문자열임")
        void 응답의_숫자_필드는_숫자_hasNext는_boolean_buildingName은_문자열임() throws Exception {
            // given
            given(buildingService.findNearbyDeals(KEY, 12, true, 0)).willReturn(nearby(null, null));

            // when
            ResultActions result = mockMvc.perform(get("/buildings/{id}/nearby-deals", ID));

            // then
            result.andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.hasNext").isBoolean())
                    .andExpect(jsonPath("$.data.totalCount").isNumber())
                    .andExpect(jsonPath("$.data.deals[0].id").isNumber())
                    .andExpect(jsonPath("$.data.deals[0].amount").isNumber())
                    .andExpect(jsonPath("$.data.deals[0].month.year").isNumber())
                    .andExpect(jsonPath("$.data.deals[0].buildingName").isString())
                    .andExpect(jsonPath("$.data.deals[0].buildingId").value("11440-망원동-600"))
                    .andExpect(jsonPath("$.data.deals[0].contract").value(nullValue()))
                    .andExpect(jsonPath("$.data.deals[0].monthlyRent").value(nullValue()));
        }

        @Test
        @DisplayName("page가 정수가 아니면 400을 반환함")
        void page가_정수가_아니면_400을_반환함() throws Exception {
            // when
            ResultActions result =
                    mockMvc.perform(get("/buildings/{id}/nearby-deals", ID).param("page", "a"));

            // then
            assertInvalidRequest(result);
        }

        @ParameterizedTest
        @ValueSource(strings = {"0", "13"})
        @DisplayName("period가 6, 12, 24가 아니면 400을 반환함")
        void period가_6_12_24가_아니면_400을_반환함(String period) throws Exception {
            // when
            ResultActions result =
                    mockMvc.perform(get("/buildings/{id}/nearby-deals", ID).param("period", period));

            // then
            assertInvalidRequest(result);
        }

        @ParameterizedTest
        @ValueSource(strings = {"6", "12", "24"})
        @DisplayName("period 6, 12, 24는 통과함")
        void period_6_12_24는_통과함(String period) throws Exception {
            // given
            givenAnyRequest();

            // when
            ResultActions result =
                    mockMvc.perform(get("/buildings/{id}/nearby-deals", ID).param("period", period));

            // then
            result.andExpect(status().isOk());
        }

        @ParameterizedTest
        @ValueSource(strings = {"sale", "JEONSE"})
        @DisplayName("type이 jeonse, wolse가 아니면 400을 반환함")
        void type이_jeonse_wolse가_아니면_400을_반환함(String type) throws Exception {
            // when
            ResultActions result =
                    mockMvc.perform(get("/buildings/{id}/nearby-deals", ID).param("type", type));

            // then
            assertInvalidRequest(result);
        }

        @Test
        @DisplayName("page가 음수면 400을 반환함")
        void page가_음수면_400을_반환함() throws Exception {
            // when
            ResultActions result =
                    mockMvc.perform(get("/buildings/{id}/nearby-deals", ID).param("page", "-1"));

            // then
            assertInvalidRequest(result);
        }

        @Test
        @DisplayName("id 형식이 맞지 않으면 404를 반환함")
        void id_형식이_맞지_않으면_404를_반환함() throws Exception {
            // when
            ResultActions result = mockMvc.perform(get("/buildings/{id}/nearby-deals", "abc"));

            // then
            assertBuildingNotFound(result);
        }

        @Test
        @DisplayName("서비스가 BUILDING_NOT_FOUND를 던지면 404를 반환함")
        void 서비스가_BUILDING_NOT_FOUND를_던지면_404를_반환함() throws Exception {
            // given
            given(buildingService.findNearbyDeals(KEY, 12, true, 0))
                    .willThrow(new BusinessException(ErrorCode.BUILDING_NOT_FOUND));

            // when
            ResultActions result = mockMvc.perform(get("/buildings/{id}/nearby-deals", ID));

            // then
            assertBuildingNotFound(result);
        }
    }

    @Nested
    @DisplayName("GET /buildings")
    class Search {

        private static final BuildingKey KEY = new BuildingKey("11440", "망원동", "123-4");

        private DealGroupSearchPage page(String name, YearMonth latestNewJeonseMonth, boolean hasNext) {
            return new DealGroupSearchPage(
                    List.of(new DealGroupSummary(KEY, name, "마포구 망원동 123-4", latestNewJeonseMonth)), hasNext);
        }

        private void assertError(ResultActions result, String code) throws Exception {
            result.andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.code").value(code));
        }

        @Test
        @DisplayName("응답의 id는 문자열, latestNewJeonseMonth는 연월 객체, hasNext는 boolean임")
        void 응답의_id는_문자열_latestNewJeonseMonth는_연월_객체_hasNext는_boolean임() throws Exception {
            // given
            given(buildingSearchService.search("망원", 0)).willReturn(page("망원 OO빌라", YearMonth.of(2026, 10), true));

            // when
            ResultActions result = mockMvc.perform(get("/buildings").param("keyword", "망원"));

            // then
            result.andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.buildings[0].id").value("11440-망원동-123-4"))
                    .andExpect(jsonPath("$.data.buildings[0].name").value("망원 OO빌라"))
                    .andExpect(jsonPath("$.data.buildings[0].lotAddress").value("마포구 망원동 123-4"))
                    .andExpect(jsonPath("$.data.buildings[0].latestNewJeonseMonth.year")
                            .value(2026))
                    .andExpect(jsonPath("$.data.buildings[0].latestNewJeonseMonth.month")
                            .value(10))
                    .andExpect(jsonPath("$.data.hasNext").value(true));
        }

        @Test
        @DisplayName("null 필드도 키를 유지함")
        void null_필드도_키를_유지함() throws Exception {
            // given
            given(buildingSearchService.search("망원", 0)).willReturn(page(null, null, false));

            // when
            ResultActions result = mockMvc.perform(get("/buildings").param("keyword", "망원"));

            // then
            result.andExpect(jsonPath("$.data.buildings[0].name").value(nullValue()))
                    .andExpect(
                            jsonPath("$.data.buildings[0].latestNewJeonseMonth").value(nullValue()));
        }

        @Test
        @DisplayName("결과가 없으면 빈 buildings와 hasNext false를 반환함")
        void 결과가_없으면_빈_buildings와_hasNext_false를_반환함() throws Exception {
            // given
            given(buildingSearchService.search("망원", 3)).willReturn(new DealGroupSearchPage(List.of(), false));

            // when
            ResultActions result =
                    mockMvc.perform(get("/buildings").param("keyword", "망원").param("page", "3"));

            // then
            result.andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.buildings").isEmpty())
                    .andExpect(jsonPath("$.data.hasNext").value(false));
        }

        @Test
        @DisplayName("keyword는 앞뒤 공백을 제거하고 page와 함께 검색함")
        void keyword는_앞뒤_공백을_제거하고_page와_함께_검색함() throws Exception {
            // given
            given(buildingSearchService.search("망원 빌라", 2)).willReturn(page("망원 OO빌라", null, false));

            // when
            ResultActions result = mockMvc.perform(
                    get("/buildings").param("keyword", "  망원 빌라 ").param("page", "2"));

            // then
            result.andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.buildings[0].name").value("망원 OO빌라"));
        }

        @Test
        @DisplayName("keyword가 100자이고 10단어면 통과함")
        void keyword가_100자이고_10단어면_통과함() throws Exception {
            // given
            String hundredChars = "가".repeat(100);
            String tenWords = "가 나 다 라 마 바 사 아 자 차";
            given(buildingSearchService.search(any(), anyInt())).willReturn(page(null, null, false));

            // when
            ResultActions chars = mockMvc.perform(get("/buildings").param("keyword", hundredChars));
            ResultActions words = mockMvc.perform(get("/buildings").param("keyword", tenWords));

            // then
            chars.andExpect(status().isOk());
            words.andExpect(status().isOk());
        }

        @Test
        @DisplayName("keyword가 없으면 400 KEYWORD_TOO_SHORT를 반환함")
        void keyword가_없으면_400_KEYWORD_TOO_SHORT를_반환함() throws Exception {
            // when
            ResultActions result = mockMvc.perform(get("/buildings"));

            // then
            assertError(result, "KEYWORD_TOO_SHORT");
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "   ", "가", " 가 "})
        @DisplayName("keyword가 공백이거나 앞뒤 공백 제거 후 2자 미만이면 400 KEYWORD_TOO_SHORT를 반환함")
        void keyword가_공백이거나_앞뒤_공백_제거_후_2자_미만이면_400_KEYWORD_TOO_SHORT를_반환함(String keyword) throws Exception {
            // when
            ResultActions result = mockMvc.perform(get("/buildings").param("keyword", keyword));

            // then
            assertError(result, "KEYWORD_TOO_SHORT");
        }

        @Test
        @DisplayName("keyword가 100자를 넘으면 400 INVALID_REQUEST를 반환함")
        void keyword가_100자를_넘으면_400_INVALID_REQUEST를_반환함() throws Exception {
            // when
            ResultActions result = mockMvc.perform(get("/buildings").param("keyword", "가".repeat(101)));

            // then
            assertError(result, "INVALID_REQUEST");
        }

        @Test
        @DisplayName("keyword가 11단어면 400 INVALID_REQUEST를 반환함")
        void keyword가_11단어면_400_INVALID_REQUEST를_반환함() throws Exception {
            // when
            ResultActions result = mockMvc.perform(get("/buildings").param("keyword", "가 나 다 라 마 바 사 아 자 차 카"));

            // then
            assertError(result, "INVALID_REQUEST");
        }

        @Test
        @DisplayName("page가 음수면 400 INVALID_REQUEST를 반환함")
        void page가_음수면_400_INVALID_REQUEST를_반환함() throws Exception {
            // when
            ResultActions result =
                    mockMvc.perform(get("/buildings").param("keyword", "망원").param("page", "-1"));

            // then
            assertError(result, "INVALID_REQUEST");
        }

        @Test
        @DisplayName("page가 정수가 아니면 400 INVALID_REQUEST를 반환함")
        void page가_정수가_아니면_400_INVALID_REQUEST를_반환함() throws Exception {
            // when
            ResultActions result =
                    mockMvc.perform(get("/buildings").param("keyword", "망원").param("page", "a"));

            // then
            assertError(result, "INVALID_REQUEST");
        }
    }
}
