package kr.jipsee.deal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.tuple;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import kr.jipsee.TestcontainersConfiguration;
import kr.jipsee.buildingregister.dto.BuildingRegisterInfo;
import kr.jipsee.deal.dto.BuildingInfo;
import kr.jipsee.deal.dto.BuildingKey;
import kr.jipsee.deal.dto.DealType;
import kr.jipsee.deal.dto.GroupDeal;
import kr.jipsee.deal.dto.NearbyDealItem;
import kr.jipsee.deal.dto.NearbyDeals;
import kr.jipsee.global.exception.BusinessException;
import kr.jipsee.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class BuildingServiceTest {

    private static final String MAPO = "11440";
    private static final String MANGWON = "망원동";
    private static final BuildingKey KEY = new BuildingKey(MAPO, MANGWON, "519");
    private static final LocalDate SEP_15 = LocalDate.of(2026, 9, 15);
    private static final LocalDate LONG_AGO = LocalDate.of(2020, 1, 1);

    @Autowired
    BuildingService buildingService;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("delete from rent_deal");
        jdbcTemplate.update("delete from sale_deal");
        jdbcTemplate.update("delete from collect_status");
        jdbcTemplate.update("delete from deal_group");
        jdbcTemplate.update("delete from building_register");
    }

    private void insertRent(
            long id,
            String sigunguCode,
            String legalDongName,
            String lotNumber,
            String houseName,
            LocalDate dealDate,
            String area,
            int monthlyRent) {
        jdbcTemplate.update(
                "insert into rent_deal (id, sigungu_code, legal_dong_name, lot_number, house_name, exclusive_area,"
                        + " deal_date, deposit, monthly_rent, contract_type)"
                        + " values (?, ?, ?, ?, ?, ?, ?, 30000, ?, '신규')",
                id,
                sigunguCode,
                legalDongName,
                lotNumber,
                houseName,
                new BigDecimal(area),
                dealDate,
                monthlyRent);
    }

    private void insertSale(long id, String houseName, LocalDate dealDate, String area, String cancellationType) {
        jdbcTemplate.update(
                "insert into sale_deal (id, sigungu_code, legal_dong_name, lot_number, house_name, exclusive_area,"
                        + " deal_date, deal_amount, cancellation_type) values (?, ?, ?, ?, ?, ?, ?, 90000, ?)",
                id,
                MAPO,
                MANGWON,
                "519",
                houseName,
                new BigDecimal(area),
                dealDate,
                cancellationType);
    }

    private void insertDealGroup(String lotNumber, String displayName) {
        jdbcTemplate.update(
                "insert into deal_group (sigungu_code, legal_dong_name, lot_number, display_name, last_deal_date)"
                        + " values (?, ?, ?, ?, ?)",
                MAPO,
                MANGWON,
                lotNumber,
                displayName,
                SEP_15);
    }

    private void loadedAt(String source, LocalDateTime loadedAt) {
        jdbcTemplate.update("insert into collect_status (source, loaded_at) values (?, ?)", source, loadedAt);
    }

    @Nested
    @DisplayName("find")
    class Find {

        @Test
        @DisplayName("전월세와 매매 이력을 계약일 최신순으로 반환하고 이름은 글자 있는 가장 늦은 house_name임")
        void 전월세와_매매_이력을_계약일_최신순으로_반환하고_이름은_글자_있는_가장_늦은_house_name임() {
            // given
            insertRent(1, MAPO, MANGWON, "519", "망원 OO빌라", SEP_15, "59.99", 0);
            insertSale(2, "망원 하이츠", LocalDate.of(2026, 10, 1), "84.50", "O");
            insertRent(3, MAPO, MANGWON, "519", "망원 구빌라", LocalDate.of(2026, 8, 1), "59.99", 50);

            // when
            BuildingInfo info = buildingService.find(KEY);

            // then
            assertThat(info.key()).isEqualTo(KEY);
            assertThat(info.name()).isEqualTo("망원 하이츠");
            assertThat(info.address()).isEqualTo("마포구 망원동 519");
            assertThat(info.deals()).extracting(GroupDeal::id).containsExactly(2L, 1L, 3L);
            assertThat(info.deals())
                    .extracting(GroupDeal::type)
                    .containsExactly(DealType.SALE, DealType.JEONSE, DealType.WOLSE);
            assertThat(info.deals()).extracting(GroupDeal::cancelled).containsExactly(true, false, false);
        }

        @Test
        @DisplayName("글자 있는 house_name이 없으면 이름이 null이고 주소는 채움")
        void 글자_있는_house_name이_없으면_이름이_null이고_주소는_채움() {
            // given
            insertRent(1, MAPO, MANGWON, "519", "373-3", SEP_15, "59.99", 0);
            insertRent(2, MAPO, MANGWON, "519", null, LocalDate.of(2026, 8, 1), "59.99", 0);

            // when
            BuildingInfo info = buildingService.find(KEY);

            // then
            assertThat(info.name()).isNull();
            assertThat(info.address()).isEqualTo("마포구 망원동 519");
        }

        @Test
        @DisplayName("건물 id가 같은 표제부 동을 register에 담고 없으면 빈 목록임")
        void 건물_id가_같은_표제부_동을_register에_담고_없으면_빈_목록임() {
            // given
            insertRent(1, MAPO, MANGWON, "519", "망원 OO빌라", SEP_15, "59.99", 0);
            jdbcTemplate.update("insert into building_register (management_register_key, building_id, sigungu_code,"
                    + " legal_dong_code, plat_gb_cd, bun, ji, dong_name, household_count)"
                    + " values ('K1', '11440-망원동-519', '11440', '10100', '0', '0519', '0000', '101동', 12)");

            // when
            BuildingInfo linked = buildingService.find(KEY);
            jdbcTemplate.update("delete from building_register");
            BuildingInfo unlinked = buildingService.find(KEY);

            // then
            assertThat(linked.register())
                    .extracting(BuildingRegisterInfo::dongName, BuildingRegisterInfo::householdCount)
                    .containsExactly(tuple("101동", 12));
            assertThat(unlinked.register()).isEmpty();
        }

        @Test
        @DisplayName("거래 건물명이 없으면 deal_group의 display_name을 이름으로 씀")
        void 거래_건물명이_없으면_deal_group의_display_name을_이름으로_씀() {
            // given
            insertRent(1, MAPO, MANGWON, "519", null, SEP_15, "59.99", 0);
            insertDealGroup("519", "대장 빌라");

            // when
            BuildingInfo info = buildingService.find(KEY);

            // then
            assertThat(info.name()).isEqualTo("대장 빌라");
        }

        @Test
        @DisplayName("거래 건물명이 있으면 deal_group의 display_name보다 우선함")
        void 거래_건물명이_있으면_deal_group의_display_name보다_우선함() {
            // given
            insertRent(1, MAPO, MANGWON, "519", "망원 OO빌라", SEP_15, "59.99", 0);
            insertDealGroup("519", "대장 빌라");

            // when
            BuildingInfo info = buildingService.find(KEY);

            // then
            assertThat(info.name()).isEqualTo("망원 OO빌라");
        }

        @Test
        @DisplayName("같은 키의 거래가 없으면 BUILDING_NOT_FOUND를 던짐")
        void 같은_키의_거래가_없으면_BUILDING_NOT_FOUND를_던짐() {
            // given
            insertRent(1, MAPO, MANGWON, "600", "망원 OO빌라", SEP_15, "59.99", 0);

            // when
            Throwable thrown = catchThrowable(() -> buildingService.find(KEY));

            // then
            assertThat(thrown)
                    .isInstanceOf(BusinessException.class)
                    .hasFieldOrPropertyWithValue("errorCode", ErrorCode.BUILDING_NOT_FOUND);
        }

        @Test
        @DisplayName("시군구명을 찾을 수 없으면 IllegalStateException을 던짐")
        void 시군구명을_찾을_수_없으면_IllegalStateException을_던짐() {
            // given
            insertRent(1, "99999", MANGWON, "519", "망원 OO빌라", SEP_15, "59.99", 0);

            // when
            Throwable thrown = catchThrowable(() -> buildingService.find(new BuildingKey("99999", MANGWON, "519")));

            // then
            assertThat(thrown).isInstanceOf(IllegalStateException.class).hasMessageContaining("99999");
        }
    }

    @Nested
    @DisplayName("findNearbyDeals")
    class FindNearbyDeals {

        private static final LocalDateTime LOADED_AT = LocalDateTime.of(2026, 11, 19, 4, 2);

        /** 기준 건물의 면적은 전월세 30.00, 매매 40.00이며 어느 기간에도 들어가지 않는 계약일임 */
        private void insertBase() {
            insertRent(900, MAPO, MANGWON, "519", "기준빌라", LONG_AGO, "30.00", 0);
            insertSale(901, "기준빌라", LONG_AGO, "40.00", null);
        }

        private void insertNearby(long id, LocalDate dealDate, String area, int monthlyRent) {
            insertRent(id, MAPO, MANGWON, "600", "이웃빌라", dealDate, area, monthlyRent);
        }

        private List<Long> ids(NearbyDeals result) {
            return result.deals().stream().map(NearbyDealItem::id).toList();
        }

        @Test
        @DisplayName("기준 건물에 거래가 없으면 BUILDING_NOT_FOUND를 던짐")
        void 기준_건물에_거래가_없으면_BUILDING_NOT_FOUND를_던짐() {
            // given
            loadedAt("RENT_DEAL", LOADED_AT);
            insertNearby(1, SEP_15, "59.99", 0);

            // when
            Throwable thrown = catchThrowable(() -> buildingService.findNearbyDeals(KEY, 12, true, 0));

            // then
            assertThat(thrown)
                    .isInstanceOf(BusinessException.class)
                    .hasFieldOrPropertyWithValue("errorCode", ErrorCode.BUILDING_NOT_FOUND);
        }

        @Test
        @DisplayName("전용면적은 기준 건물의 최솟값 10㎡ 아래부터 최댓값 10㎡ 위까지만 포함함")
        void 전용면적은_기준_건물의_최솟값_10_아래부터_최댓값_10_위까지만_포함함() {
            // given
            loadedAt("RENT_DEAL", LOADED_AT);
            insertBase();
            insertNearby(1, SEP_15, "19.99", 0);
            insertNearby(2, SEP_15, "20.00", 0);
            insertNearby(3, SEP_15, "35.00", 0);
            insertNearby(4, SEP_15, "50.00", 0);
            insertNearby(5, SEP_15, "50.01", 0);

            // when
            NearbyDeals result = buildingService.findNearbyDeals(KEY, 12, true, 0);

            // then
            assertThat(ids(result)).containsExactlyInAnyOrder(2L, 3L, 4L);
            assertThat(result.totalCount()).isEqualTo(3);
        }

        @ParameterizedTest
        @CsvSource({
            "2026-11-19T04:02:00, 6, 2026-06-01, 2026-05-31, 2026-11-30, 2026-12-01",
            "2026-11-19T04:02:00, 12, 2025-12-01, 2025-11-30, 2026-11-30, 2026-12-01",
            "2026-11-19T04:02:00, 24, 2024-12-01, 2024-11-30, 2026-11-30, 2026-12-01",
            "2026-02-10T04:00:00, 12, 2025-03-01, 2025-02-28, 2026-02-28, 2026-03-01"
        })
        @DisplayName("기준 월을 포함한 period개월의 첫날부터 기준 월 말일까지의 거래만 포함함")
        void 기준_월을_포함한_period개월의_첫날부터_기준_월_말일까지의_거래만_포함함(
                LocalDateTime loadedAt,
                int period,
                LocalDate first,
                LocalDate beforeFirst,
                LocalDate last,
                LocalDate afterLast) {
            // given
            loadedAt("RENT_DEAL", loadedAt);
            insertBase();
            insertNearby(1, first, "35.00", 0);
            insertNearby(2, beforeFirst, "35.00", 0);
            insertNearby(3, last, "35.00", 0);
            insertNearby(4, afterLast, "35.00", 0);

            // when
            NearbyDeals result = buildingService.findNearbyDeals(KEY, period, true, 0);

            // then
            assertThat(ids(result)).containsExactlyInAnyOrder(1L, 3L);
            assertThat(result.totalCount()).isEqualTo(2);
        }

        @Test
        @DisplayName("전세는 월세가 0인 거래만, 월세는 월세가 0보다 큰 거래만 반환함")
        void 전세는_월세가_0인_거래만_월세는_월세가_0보다_큰_거래만_반환함() {
            // given
            loadedAt("RENT_DEAL", LOADED_AT);
            insertBase();
            insertNearby(1, SEP_15, "35.00", 0);
            insertNearby(2, SEP_15, "35.00", 50);

            // when
            NearbyDeals jeonse = buildingService.findNearbyDeals(KEY, 12, true, 0);
            NearbyDeals wolse = buildingService.findNearbyDeals(KEY, 12, false, 0);

            // then
            assertThat(ids(jeonse)).containsExactly(1L);
            assertThat(jeonse.deals()).singleElement().satisfies(item -> {
                assertThat(item.type()).isEqualTo(DealType.JEONSE);
                assertThat(item.monthlyRent()).isNull();
            });
            assertThat(ids(wolse)).containsExactly(2L);
            assertThat(wolse.deals()).singleElement().satisfies(item -> {
                assertThat(item.type()).isEqualTo(DealType.WOLSE);
                assertThat(item.monthlyRent()).isEqualTo(50);
            });
        }

        @Test
        @DisplayName("같은 법정동의 다른 지번 전월세 거래는 포함하고 다른 법정동, 다른 시군구, 매매 거래는 제외함")
        void 같은_법정동의_다른_지번_전월세_거래는_포함하고_다른_법정동_다른_시군구_매매_거래는_제외함() {
            // given
            loadedAt("RENT_DEAL", LOADED_AT);
            insertBase();
            insertNearby(1, SEP_15, "35.00", 0);
            insertRent(2, MAPO, "서교동", "600", "이웃빌라", SEP_15, "35.00", 0);
            insertRent(3, "11380", MANGWON, "600", "이웃빌라", SEP_15, "35.00", 0);
            insertSale(4, "이웃빌라", SEP_15, "35.00", null);

            // when
            NearbyDeals result = buildingService.findNearbyDeals(KEY, 12, true, 0);

            // then
            assertThat(ids(result)).containsExactly(1L);
            assertThat(result.totalCount()).isEqualTo(1);
        }

        @Test
        @DisplayName("건물명이 없거나 자리표시이면 지번 주소로 대체함")
        void 건물명이_없거나_자리표시이면_지번_주소로_대체함() {
            // given
            loadedAt("RENT_DEAL", LOADED_AT);
            insertBase();
            insertNearby(1, SEP_15, "35.00", 0);
            insertRent(2, MAPO, MANGWON, "600", null, SEP_15, "35.00", 0);
            insertRent(3, MAPO, MANGWON, "600", "373-3", SEP_15, "35.00", 0);

            // when
            NearbyDeals result = buildingService.findNearbyDeals(KEY, 12, true, 0);

            // then
            assertThat(result.deals())
                    .extracting(NearbyDealItem::id, NearbyDealItem::buildingName)
                    .containsExactlyInAnyOrder(tuple(1L, "이웃빌라"), tuple(2L, "마포구 망원동 600"), tuple(3L, "마포구 망원동 600"));
        }

        @Test
        @DisplayName("거래 건물명이 없으면 display_name, 그것도 없으면 지번 주소 순으로 대체함")
        void 거래_건물명이_없으면_display_name_그것도_없으면_지번_주소_순으로_대체함() {
            // given
            loadedAt("RENT_DEAL", LOADED_AT);
            insertBase();
            insertRent(1, MAPO, MANGWON, "600", null, SEP_15, "35.00", 0);
            insertRent(2, MAPO, MANGWON, "700", null, SEP_15, "35.00", 0);
            insertRent(3, MAPO, MANGWON, "800", "이웃빌라", SEP_15, "35.00", 0);
            insertDealGroup("600", "대장 빌라");
            insertDealGroup("800", "대장 빌라");

            // when
            NearbyDeals result = buildingService.findNearbyDeals(KEY, 12, true, 0);

            // then
            assertThat(result.deals())
                    .extracting(NearbyDealItem::id, NearbyDealItem::buildingName)
                    .containsExactlyInAnyOrder(tuple(1L, "대장 빌라"), tuple(2L, "마포구 망원동 700"), tuple(3L, "이웃빌라"));
            assertThat(result.totalCount()).isEqualTo(3);
        }

        @Test
        @DisplayName("지번이 null이거나 빈 문자열인 거래는 목록과 건수에서 제외함")
        void 지번이_null이거나_빈_문자열인_거래는_목록과_건수에서_제외함() {
            // given
            loadedAt("RENT_DEAL", LOADED_AT);
            insertBase();
            insertNearby(1, SEP_15, "35.00", 0);
            insertRent(2, MAPO, MANGWON, null, "이웃빌라", SEP_15, "35.00", 0);
            insertRent(3, MAPO, MANGWON, "", "이웃빌라", SEP_15, "35.00", 0);

            // when
            NearbyDeals result = buildingService.findNearbyDeals(KEY, 12, true, 0);

            // then
            assertThat(ids(result)).containsExactly(1L);
            assertThat(result.totalCount()).isEqualTo(1);
        }

        @Test
        @DisplayName("건물 식별자는 시군구 코드, 법정동명, 지번을 하이픈으로 이음")
        void 건물_식별자는_시군구_코드_법정동명_지번을_하이픈으로_이음() {
            // given
            loadedAt("RENT_DEAL", LOADED_AT);
            insertBase();
            insertNearby(1, SEP_15, "35.00", 0);

            // when
            NearbyDeals result = buildingService.findNearbyDeals(KEY, 12, true, 0);

            // then
            assertThat(result.deals()).extracting(NearbyDealItem::buildingId).containsExactly("11440-망원동-600");
        }

        @Test
        @DisplayName("collect_status에 RENT_DEAL 행이 없으면 IllegalStateException을 던짐")
        void collect_status에_RENT_DEAL_행이_없으면_IllegalStateException을_던짐() {
            // given
            loadedAt("SALE_DEAL", LOADED_AT);
            insertBase();
            insertNearby(1, SEP_15, "35.00", 0);

            // when
            Throwable thrown = catchThrowable(() -> buildingService.findNearbyDeals(KEY, 12, true, 0));

            // then
            assertThat(thrown).isInstanceOf(IllegalStateException.class);
        }
    }
}
