package kr.jipsee.deal.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import kr.jipsee.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/** 검색어 규칙(검색어 분류, 지번과 지역과 이름 단어의 AND)을 검색어 해석, 법정동 사전, deal_group 조회를 거친 결과 건물로 검증함 */
@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class BuildingSearchRulesTest {

    private static final String MAPO = "11440";
    private static final String EUNPYEONG = "11380";

    @Autowired
    BuildingSearchService buildingSearchService;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("delete from deal_group");
        jdbcTemplate.update("delete from collect_status");
        jdbcTemplate.update(
                "insert into collect_status (source, loaded_at) values ('RENT_DEAL', ?)",
                LocalDateTime.of(2026, 11, 19, 4, 2));
    }

    private void insert(String sigunguCode, String legalDongName, String lotNumber, String name) {
        jdbcTemplate.update(
                "insert into deal_group (sigungu_code, legal_dong_name, lot_number, name, last_deal_date)"
                        + " values (?, ?, ?, ?, ?)",
                sigunguCode,
                legalDongName,
                lotNumber,
                name,
                LocalDate.of(2026, 11, 1));
    }

    private void insertMapo(String lotNumber, String name) {
        insert(MAPO, "망원동", lotNumber, name);
    }

    /** 검색 결과 건물의 id 목록 */
    private List<String> search(String keyword) {
        return buildingSearchService.search(keyword, 0).buildings().stream()
                .map(summary -> summary.key().id())
                .toList();
    }

    @Nested
    @DisplayName("지번 단어")
    class Lot {

        @Test
        @DisplayName("지번 단어 5는 5와 5-1만 일치하고 뒤에 숫자가 이어지는 51, 519는 제외함")
        void 지번_단어_5는_5와_5_1만_일치하고_뒤에_숫자가_이어지는_51_519는_제외함() {
            // given
            List.of("5", "5-1", "51", "519", "15", "12-5").forEach(lot -> insertMapo(lot, "빌라"));

            // when
            List<String> result = search("마포구 5");

            // then
            assertThat(result).containsExactlyInAnyOrder("11440-망원동-5", "11440-망원동-5-1");
        }

        @Test
        @DisplayName("지번 단어 12는 12와 12-5, 12-34를 일치하고 123은 제외함")
        void 지번_단어_12는_12와_12_5_12_34를_일치하고_123은_제외함() {
            // given
            List.of("12", "12-5", "12-34", "123", "112").forEach(lot -> insertMapo(lot, "빌라"));

            // when
            List<String> result = search("마포구 12");

            // then
            assertThat(result).containsExactlyInAnyOrder("11440-망원동-12", "11440-망원동-12-5", "11440-망원동-12-34");
        }

        @Test
        @DisplayName("지번 단어 12-5는 12-5만 일치하고 12-50, 112-5는 제외함")
        void 지번_단어_12_5는_12_5만_일치하고_12_50_112_5는_제외함() {
            // given
            List.of("12-5", "12-50", "112-5").forEach(lot -> insertMapo(lot, "빌라"));

            // when
            List<String> result = search("마포구 12-5");

            // then
            assertThat(result).containsExactly("11440-망원동-12-5");
        }

        @Test
        @DisplayName("산과 지번 사이에 공백이 있어도 산 지번만 일치하고 산 없는 지번과 뒤에 숫자가 이어지는 지번은 제외함")
        void 산과_지번_사이에_공백이_있어도_산_지번만_일치하고_산_없는_지번과_뒤에_숫자가_이어지는_지번은_제외함() {
            // given
            List.of("산10-22", "10-22", "산10-221").forEach(lot -> insertMapo(lot, "빌라"));

            // when
            List<String> result = search("마포구 산 10-22");

            // then
            assertThat(result).containsExactly("11440-망원동-산10-22");
        }

        @Test
        @DisplayName("지번 단어가 여러 개이면 모든 단어에 일치하는 지번만 반환함")
        void 지번_단어가_여러_개이면_모든_단어에_일치하는_지번만_반환함() {
            // given
            List.of("5", "5-1", "5-2").forEach(lot -> insertMapo(lot, "빌라"));

            // when
            List<String> result = search("마포구 5 5-1");

            // then
            assertThat(result).containsExactly("11440-망원동-5-1");
        }

        @Test
        @DisplayName("지번 단어만 있으면 검색하지 않고 빈 결과를 반환함")
        void 지번_단어만_있으면_검색하지_않고_빈_결과를_반환함() {
            // given
            insertMapo("123", "빌라");

            // when
            List<String> result = search("123");

            // then
            assertThat(result).isEmpty();
        }
    }

    @Nested
    @DisplayName("시군구와 법정동 단어")
    class Region {

        @Test
        @DisplayName("시군구명은 그 시군구의 건물만 반환함")
        void 시군구명은_그_시군구의_건물만_반환함() {
            // given
            insert(MAPO, "망원동", "1", "가빌라");
            insert(MAPO, "서교동", "2", "나빌라");
            insert(EUNPYEONG, "신사동", "3", "다빌라");

            // when
            List<String> result = search("마포구");

            // then
            assertThat(result).containsExactlyInAnyOrder("11440-망원동-1", "11440-서교동-2");
        }

        @Test
        @DisplayName("하위 구가 있는 시 이름은 하위 구 전부를, 구 이름은 그 구만 반환함")
        void 하위_구가_있는_시_이름은_하위_구_전부를_구_이름은_그_구만_반환함() {
            // given
            insert("41111", "율천동", "1", "가빌라");
            insert("41113", "서둔동", "2", "나빌라");
            insert("41115", "인계동", "3", "다빌라");
            insert("41117", "영통동", "4", "라빌라");
            insert(MAPO, "망원동", "5", "마빌라");

            // when
            List<String> city = search("수원시");
            List<String> district = search("장안구");
            List<String> cityAndDistrict = search("수원시 장안구");

            // then
            assertThat(city).containsExactlyInAnyOrder("41111-율천동-1", "41113-서둔동-2", "41115-인계동-3", "41117-영통동-4");
            assertThat(district).containsExactly("41111-율천동-1");
            assertThat(cityAndDistrict).containsExactly("41111-율천동-1");
        }

        @Test
        @DisplayName("법정동명은 그 법정동의 건물만 반환함")
        void 법정동명은_그_법정동의_건물만_반환함() {
            // given
            insert(MAPO, "망원동", "1", "가빌라");
            insert(MAPO, "서교동", "2", "나빌라");

            // when
            List<String> result = search("망원동");

            // then
            assertThat(result).containsExactly("11440-망원동-1");
        }

        @Test
        @DisplayName("시군구와 법정동 단어가 함께 있으면 그 시군구의 그 법정동 건물만 반환함")
        void 시군구와_법정동_단어가_함께_있으면_그_시군구의_그_법정동_건물만_반환함() {
            // given
            insert(MAPO, "망원동", "1", "가빌라");
            insert(MAPO, "서교동", "2", "나빌라");
            insert("11680", "신사동", "3", "다빌라");
            insert(EUNPYEONG, "신사동", "4", "라빌라");

            // when
            List<String> mapoMangwon = search("마포구 망원동");
            List<String> gangnamSinsa = search("강남구 신사동");

            // then
            assertThat(mapoMangwon).containsExactly("11440-망원동-1");
            assertThat(gangnamSinsa).containsExactly("11680-신사동-3");
        }

        @Test
        @DisplayName("시군구와 법정동 단어가 서로 맞지 않으면 빈 결과를 반환함")
        void 시군구와_법정동_단어가_서로_맞지_않으면_빈_결과를_반환함() {
            // given
            insert(MAPO, "망원동", "1", "가빌라");
            insert(MAPO, "서교동", "2", "나빌라");
            insert(EUNPYEONG, "신사동", "3", "다빌라");

            // when & then
            assertThat(search("마포구 은평구")).isEmpty();
            assertThat(search("망원동 서교동")).isEmpty();
            assertThat(search("은평구 망원동")).isEmpty();
        }

        @Test
        @DisplayName("2글자 이상 시군구 접두 단어는 이름이 그 단어로 시작하는 시군구 건물을 반환함")
        void 두_글자_이상_시군구_접두_단어는_이름이_그_단어로_시작하는_시군구_건물을_반환함() {
            // given
            insert(EUNPYEONG, "신사동", "1", "가빌라");
            insert("11500", "화곡동", "2", "나빌라");
            insert("26440", "대저동", "3", "다빌라");
            insert(MAPO, "망원동", "4", "라빌라");

            // when
            List<String> eunpyeong = search("은평");
            List<String> gangseo = search("강서");

            // then
            assertThat(eunpyeong).containsExactly("11380-신사동-1");
            assertThat(gangseo).containsExactlyInAnyOrder("11500-화곡동-2", "26440-대저동-3");
        }

        @Test
        @DisplayName("법정동 이름이면서 시군구 접두이면 두 조건의 건물을 모두 반환함")
        void 법정동_이름이면서_시군구_접두이면_두_조건의_건물을_모두_반환함() {
            // given
            insert("11740", "암사동", "1", "가빌라");
            insert("48250", "강동", "2", "나빌라");
            insert("48250", "장유동", "3", "다빌라");
            insert(EUNPYEONG, "신사동", "4", "라빌라");

            // when
            List<String> result = search("강동");

            // then
            assertThat(result).containsExactlyInAnyOrder("11740-암사동-1", "48250-강동-2");
        }

        @Test
        @DisplayName("합집합 단어와 법정동 단어가 함께 있으면 맞는 쪽의 건물만 반환함")
        void 합집합_단어와_법정동_단어가_함께_있으면_맞는_쪽의_건물만_반환함() {
            // given
            insert("11740", "암사동", "1", "가빌라");
            insert("11740", "천호동", "2", "나빌라");
            insert("48250", "강동", "3", "다빌라");

            // when
            List<String> result = search("강동 암사동");

            // then
            assertThat(result).containsExactly("11740-암사동-1");
        }

        @Test
        @DisplayName("법정동 접두 단어는 이름이 그 단어로 시작하는 법정동 건물을 반환하고 정확 일치 법정동 단어와 함께 쓰면 겹치는 법정동만 남음")
        void 법정동_접두_단어는_이름이_그_단어로_시작하는_법정동_건물을_반환하고_정확_일치_법정동_단어와_함께_쓰면_겹치는_법정동만_남음() {
            // given
            insert("11560", "당산동1가", "1", "가빌라");
            insert("11560", "당산동", "2", "나빌라");
            insert(MAPO, "망원동", "3", "다빌라");

            // when
            List<String> prefix = search("당산");
            List<String> prefixAndExact = search("당산 당산동1가");

            // then
            assertThat(prefix).containsExactlyInAnyOrder("11560-당산동1가-1", "11560-당산동-2");
            assertThat(prefixAndExact).containsExactly("11560-당산동1가-1");
        }

        @Test
        @DisplayName("1글자 단어는 접두 일치하지 않고 이름 단어로 쓰며 단독이면 검색하지 않음")
        void 한_글자_단어는_접두_일치하지_않고_이름_단어로_쓰며_단독이면_검색하지_않음() {
            // given
            insert("11140", "신당동", "1", "하늘빌라");
            insertMapo("2", "중앙빌라");
            insertMapo("3", "푸른빌라");

            // when
            List<String> alone = search("중");
            List<String> withRegion = search("마포구 중");

            // then
            assertThat(alone).isEmpty();
            assertThat(withRegion).containsExactly("11440-망원동-2");
        }
    }

    @Nested
    @DisplayName("그 밖의 단어")
    class Name {

        @Test
        @DisplayName("2글자 이상 이름 단어는 모두 포함한 건물만 반환함")
        void 두_글자_이상_이름_단어는_모두_포함한_건물만_반환함() {
            // given
            insertMapo("1", "푸른 하늘빌라");
            insertMapo("2", "푸른 노을빌라");
            insertMapo("3", "새 하늘빌라");

            // when
            List<String> result = search("마포구 푸른 하늘빌라");

            // then
            assertThat(result).containsExactly("11440-망원동-1");
        }

        @Test
        @DisplayName("영문이 포함된 단어와 불용어도 이름 단어로 검색하고 단어의 일부만 일치하는 이름은 제외함")
        void 영문이_포함된_단어와_불용어도_이름_단어로_검색하고_단어의_일부만_일치하는_이름은_제외함() {
            // given
            insertMapo("1", "A동 빌라");
            insertMapo("2", "정다운ville");
            insertMapo("3", "래미안 hill");
            insertMapo("4", "in 빌라");

            // when & then
            assertThat(search("마포구 A동")).containsExactly("11440-망원동-1");
            assertThat(search("마포구 hill")).containsExactly("11440-망원동-3");
            assertThat(search("마포구 in")).containsExactly("11440-망원동-4");
        }

        @Test
        @DisplayName("1글자 이름 단어는 이름에 포함된 건물만 반환하고 2글자 이상 단어와 함께 쓸 수 있음")
        void 한_글자_이름_단어는_이름에_포함된_건물만_반환하고_두_글자_이상_단어와_함께_쓸_수_있음() {
            // given
            insertMapo("1", "푸른빌라 가");
            insertMapo("2", "푸른빌라 나");
            insertMapo("3", "하늘빌라 가");

            // when
            List<String> result = search("마포구 푸른빌라 가");

            // then
            assertThat(result).containsExactly("11440-망원동-1");
        }

        @Test
        @DisplayName("이름 단어가 있으면 이름이 null인 건물은 제외하고 지역 단어만 있으면 포함함")
        void 이름_단어가_있으면_이름이_null인_건물은_제외하고_지역_단어만_있으면_포함함() {
            // given
            insertMapo("1", null);
            insertMapo("2", "푸른빌라");

            // when
            List<String> regionOnly = search("마포구");
            List<String> withName = search("마포구 푸른빌라");

            // then
            assertThat(regionOnly).containsExactlyInAnyOrder("11440-망원동-1", "11440-망원동-2");
            assertThat(withName).containsExactly("11440-망원동-2");
        }

        @Test
        @DisplayName("1글자 이름 단어만 있으면 검색하지 않고 빈 결과를 반환함")
        void 한_글자_이름_단어만_있으면_검색하지_않고_빈_결과를_반환함() {
            // given
            insertMapo("1", "가 빌라");

            // when
            List<String> result = search("가");

            // then
            assertThat(result).isEmpty();
        }

        @Test
        @DisplayName("이름 단어만 있어도 지역에 관계없이 검색함")
        void 이름_단어만_있어도_지역에_관계없이_검색함() {
            // given
            insertMapo("1", "푸른빌라");
            insert(EUNPYEONG, "신사동", "2", "푸른빌라");
            insert(EUNPYEONG, "신사동", "3", "하늘빌라");

            // when
            List<String> result = search("푸른빌라");

            // then
            assertThat(result).containsExactlyInAnyOrder("11440-망원동-1", "11380-신사동-2");
        }
    }

    @Nested
    @DisplayName("단어 결합")
    class Combination {

        @Test
        @DisplayName("지번과 시군구와 법정동과 이름 단어를 모두 만족하는 건물만 반환함")
        void 지번과_시군구와_법정동과_이름_단어를_모두_만족하는_건물만_반환함() {
            // given
            insert(MAPO, "망원동", "5", "푸른빌라");
            insert(MAPO, "망원동", "6", "푸른빌라");
            insert(MAPO, "망원동", "5-1", "하늘빌라");
            insert(MAPO, "서교동", "5", "푸른빌라");
            insert(EUNPYEONG, "신사동", "5", "푸른빌라");

            // when
            List<String> result = search("마포구 망원동 5 푸른빌라");

            // then
            assertThat(result).containsExactly("11440-망원동-5");
        }

        @Test
        @DisplayName("지번과 시군구와 이름 중 하나라도 맞지 않으면 제외함")
        void 지번과_시군구와_이름_중_하나라도_맞지_않으면_제외함() {
            // given
            insert(MAPO, "망원동", "5", "푸른빌라");
            insert(MAPO, "망원동", "6", "푸른빌라");
            insert(EUNPYEONG, "신사동", "5", "푸른빌라");
            insert(MAPO, "서교동", "5", "하늘빌라");

            // when
            List<String> result = search("마포구 5 푸른빌라");

            // then
            assertThat(result).containsExactly("11440-망원동-5");
        }
    }

    @Nested
    @DisplayName("단어 정리")
    class Cleaning {

        @Test
        @DisplayName("큰따옴표를 제거하고 기호뿐인 단어는 무시하며 중복 단어는 한 번만 적용함")
        void 큰따옴표를_제거하고_기호뿐인_단어는_무시하며_중복_단어는_한_번만_적용함() {
            // given
            insertMapo("1", "푸른빌라");
            insertMapo("2", "하늘빌라");

            // when
            List<String> result = search("마포구 \"푸른빌라\" - () 푸른빌라");

            // then
            assertThat(result).containsExactly("11440-망원동-1");
        }
    }
}
