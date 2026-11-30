package kr.jipsee.deal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.tuple;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.stream.IntStream;
import kr.jipsee.TestcontainersConfiguration;
import kr.jipsee.deal.dto.BuildingKey;
import kr.jipsee.deal.dto.DealGroupSearchPage;
import kr.jipsee.deal.dto.DealGroupSummary;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class BuildingSearchServiceTest {

    private static final String KEYWORD = "마포구";
    private static final LocalDate NOV_1 = LocalDate.of(2026, 11, 1);

    @Autowired
    BuildingSearchService buildingSearchService;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("delete from deal_group");
        jdbcTemplate.update("delete from collect_status");
    }

    private void insertGroup(String sigunguCode, String lotNumber, String name, LocalDate latestNewJeonseDate) {
        jdbcTemplate.update(
                "insert into deal_group (sigungu_code, legal_dong_name, lot_number, name, last_deal_date,"
                        + " latest_new_jeonse_date) values (?, '망원동', ?, ?, ?, ?)",
                sigunguCode,
                lotNumber,
                name,
                NOV_1,
                latestNewJeonseDate);
    }

    private void insertGroups(int count) {
        IntStream.rangeClosed(1, count).forEach(i -> insertGroup("11440", String.format("%03d", i), "빌라" + i, null));
    }

    private void loadedAt(String source, LocalDateTime loadedAt) {
        jdbcTemplate.update("insert into collect_status (source, loaded_at) values (?, ?)", source, loadedAt);
    }

    private void givenRentLoadedInNovember() {
        loadedAt("RENT_DEAL", LocalDateTime.of(2026, 11, 19, 4, 2));
    }

    @Test
    @DisplayName("일치하는 건물이 20개이면 hasNext가 false임")
    void 일치하는_건물이_20개이면_hasNext가_false임() {
        // given
        givenRentLoadedInNovember();
        insertGroups(20);

        // when
        DealGroupSearchPage page = buildingSearchService.search(KEYWORD, 0);

        // then
        assertThat(page.buildings()).hasSize(20);
        assertThat(page.hasNext()).isFalse();
    }

    @Test
    @DisplayName("일치하는 건물이 45개이면 20건씩 나누고 마지막 페이지에서만 hasNext가 false임")
    void 일치하는_건물이_45개이면_20건씩_나누고_마지막_페이지에서만_hasNext가_false임() {
        // given
        givenRentLoadedInNovember();
        insertGroups(45);

        // when
        DealGroupSearchPage first = buildingSearchService.search(KEYWORD, 0);
        DealGroupSearchPage second = buildingSearchService.search(KEYWORD, 1);
        DealGroupSearchPage last = buildingSearchService.search(KEYWORD, 2);

        // then
        assertThat(first.buildings()).hasSize(20);
        assertThat(first.hasNext()).isTrue();
        assertThat(second.buildings()).hasSize(20);
        assertThat(second.hasNext()).isTrue();
        assertThat(last.buildings()).hasSize(5);
        assertThat(last.hasNext()).isFalse();
        assertThat(first.buildings())
                .extracting(DealGroupSummary::key)
                .doesNotContainAnyElementsOf(
                        second.buildings().stream().map(DealGroupSummary::key).toList());
    }

    @Test
    @DisplayName("범위를 넘은 page는 빈 결과를 반환함")
    void 범위를_넘은_page는_빈_결과를_반환함() {
        // given
        insertGroups(3);

        // when
        DealGroupSearchPage page = buildingSearchService.search(KEYWORD, 100);

        // then
        assertThat(page.buildings()).isEmpty();
        assertThat(page.hasNext()).isFalse();
    }

    @Test
    @DisplayName("page가 int 최댓값이어도 오류 없이 빈 결과를 반환함")
    void page가_int_최댓값이어도_오류_없이_빈_결과를_반환함() {
        // given
        insertGroups(3);

        // when
        DealGroupSearchPage page = buildingSearchService.search(KEYWORD, Integer.MAX_VALUE);

        // then
        assertThat(page.buildings()).isEmpty();
        assertThat(page.hasNext()).isFalse();
    }

    @Test
    @DisplayName("검색할 수 없는 검색어이면 일치하는 지번이 있어도 빈 결과를 반환함")
    void 검색할_수_없는_검색어이면_일치하는_지번이_있어도_빈_결과를_반환함() {
        // given
        givenRentLoadedInNovember();
        insertGroup("11440", "5", "빌라", null);

        // when
        DealGroupSearchPage page = buildingSearchService.search("5", 0);

        // then
        assertThat(page.buildings()).isEmpty();
        assertThat(page.hasNext()).isFalse();
    }

    @Test
    @DisplayName("신규 전세 계약일이 기준 월 11개월 전의 1일이면 그 연월을 반환하고 하루 전이면 null임")
    void 신규_전세_계약일이_기준_월_11개월_전의_1일이면_그_연월을_반환하고_하루_전이면_null임() {
        // given
        givenRentLoadedInNovember();
        insertGroup("11440", "1", "빌라1", LocalDate.of(2025, 12, 1));
        insertGroup("11440", "2", "빌라2", LocalDate.of(2025, 11, 30));
        insertGroup("11440", "3", "빌라3", null);
        insertGroup("11440", "4", "빌라4", LocalDate.of(2026, 11, 30));

        // when
        DealGroupSearchPage page = buildingSearchService.search(KEYWORD, 0);

        // then
        assertThat(page.buildings())
                .extracting(summary -> summary.key().lotNumber(), DealGroupSummary::latestNewJeonseMonth)
                .containsExactlyInAnyOrder(
                        tuple("1", YearMonth.of(2025, 12)),
                        tuple("2", null),
                        tuple("3", null),
                        tuple("4", YearMonth.of(2026, 11)));
    }

    @Test
    @DisplayName("기준 월은 collect_status의 RENT_DEAL 월이므로 매매 수집 월은 영향을 주지 않음")
    void 기준_월은_collect_status의_RENT_DEAL_월이므로_매매_수집_월은_영향을_주지_않음() {
        // given
        loadedAt("SALE_DEAL", LocalDateTime.of(2026, 12, 20, 4, 2));
        loadedAt("RENT_DEAL", LocalDateTime.of(2026, 11, 19, 4, 2));
        insertGroup("11440", "1", "빌라1", LocalDate.of(2025, 12, 1));

        // when
        DealGroupSearchPage page = buildingSearchService.search(KEYWORD, 0);

        // then
        assertThat(page.buildings())
                .singleElement()
                .extracting(DealGroupSummary::latestNewJeonseMonth)
                .isEqualTo(YearMonth.of(2025, 12));
    }

    @Test
    @DisplayName("id와 이름과 지번 주소를 반환함")
    void id와_이름과_지번_주소를_반환함() {
        // given
        givenRentLoadedInNovember();
        insertGroup("11440", "1-2", "망원 OO빌라", null);

        // when
        DealGroupSearchPage page = buildingSearchService.search(KEYWORD, 0);

        // then
        assertThat(page.buildings()).singleElement().satisfies(summary -> {
            assertThat(summary.key()).isEqualTo(new BuildingKey("11440", "망원동", "1-2"));
            assertThat(summary.key().id()).isEqualTo("11440-망원동-1-2");
            assertThat(summary.name()).isEqualTo("망원 OO빌라");
            assertThat(summary.lotAddress()).isEqualTo("마포구 망원동 1-2");
        });
    }

    @Test
    @DisplayName("이름이 null인 건물도 지역 검색에서 이름 없이 반환함")
    void 이름이_null인_건물도_지역_검색에서_이름_없이_반환함() {
        // given
        givenRentLoadedInNovember();
        insertGroup("11440", "1", null, null);

        // when
        DealGroupSearchPage page = buildingSearchService.search(KEYWORD, 0);

        // then
        assertThat(page.buildings()).singleElement().satisfies(summary -> {
            assertThat(summary.name()).isNull();
            assertThat(summary.lotAddress()).isEqualTo("마포구 망원동 1");
        });
    }

    @Test
    @DisplayName("시군구명을 찾을 수 없으면 IllegalStateException을 던짐")
    void 시군구명을_찾을_수_없으면_IllegalStateException을_던짐() {
        // given
        givenRentLoadedInNovember();
        insertGroup("99999", "1", "푸른빌라", null);

        // when
        Throwable thrown = catchThrowable(() -> buildingSearchService.search("푸른빌라", 0));

        // then
        assertThat(thrown).isInstanceOf(IllegalStateException.class).hasMessageContaining("99999");
    }

    @Test
    @DisplayName("결과가 있는데 RENT_DEAL 기준 월 행이 없으면 IllegalStateException을 던짐")
    void 결과가_있는데_RENT_DEAL_기준_월_행이_없으면_IllegalStateException을_던짐() {
        // given
        loadedAt("SALE_DEAL", LocalDateTime.of(2026, 11, 19, 4, 2));
        insertGroup("11440", "1", "빌라1", null);

        // when
        Throwable thrown = catchThrowable(() -> buildingSearchService.search(KEYWORD, 0));

        // then
        assertThat(thrown).isInstanceOf(IllegalStateException.class);
    }
}
