package kr.jipsee.deal.service;

import static org.assertj.core.api.Assertions.assertThat;

import kr.jipsee.deal.dto.RegionFilter;
import kr.jipsee.deal.dto.SearchCondition;
import kr.jipsee.region.LegalDongCsvRepository;
import kr.jipsee.region.RegionService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** 실제 법정동 사전으로 검색어를 분류함. 분류가 검색 결과에 미치는 규칙은 BuildingSearchRulesTest에서 검증함 */
class SearchKeywordParserTest {

    private static final SearchKeywordParser PARSER =
            new SearchKeywordParser(new RegionService(new LegalDongCsvRepository()));

    @Nested
    @DisplayName("지번 단어")
    class Lot {

        @Test
        @DisplayName("숫자 지번과 산 지번을 지번 단어로 분류함")
        void 숫자_지번과_산_지번을_지번_단어로_분류함() {
            // when
            SearchCondition condition = PARSER.parse("5 12-5 산10-22");

            // then
            assertThat(condition.lotWords()).containsExactly("5", "12-5", "산10-22");
            assertThat(condition.nameWords()).isEmpty();
            assertThat(condition.region()).isEqualTo(RegionFilter.absent());
        }

        @Test
        @DisplayName("홀로 있는 산이 숫자 지번 바로 앞에 있으면 합쳐서 지번 단어로 분류함")
        void 홀로_있는_산이_숫자_지번_바로_앞에_있으면_합쳐서_지번_단어로_분류함() {
            // when
            SearchCondition condition = PARSER.parse("증산동 산 10-22");

            // then
            assertThat(condition.lotWords()).containsExactly("산10-22");
            assertThat(condition.nameWords()).isEmpty();
        }

        @Test
        @DisplayName("지번이 뒤따르지 않는 산은 1자 이름 단어로 분류함")
        void 지번이_뒤따르지_않는_산은_1자_이름_단어로_분류함() {
            // when
            SearchCondition condition = PARSER.parse("산 푸른빌라");

            // then
            assertThat(condition.lotWords()).isEmpty();
            assertThat(condition.nameWords()).containsExactly("산", "푸른빌라");
            assertThat(condition.fulltextWords()).containsExactly("푸른빌라");
        }

        @Test
        @DisplayName("지번 단어만 있으면 검색할 수 없음")
        void 지번_단어만_있으면_검색할_수_없음() {
            // when
            SearchCondition condition = PARSER.parse("123");

            // then
            assertThat(condition.searchable()).isFalse();
        }
    }

    @Nested
    @DisplayName("지역 단어")
    class Region {

        @Test
        @DisplayName("시군구와 법정동 단어는 이름 단어로 분류하지 않고 검색할 수 있음")
        void 시군구와_법정동_단어는_이름_단어로_분류하지_않고_검색할_수_있음() {
            // when
            SearchCondition sigungu = PARSER.parse("마포구");
            SearchCondition legalDong = PARSER.parse("망원동");
            SearchCondition both = PARSER.parse("마포구 망원동");

            // then
            assertThat(sigungu.nameWords()).isEmpty();
            assertThat(sigungu.searchable()).isTrue();
            assertThat(legalDong.nameWords()).isEmpty();
            assertThat(legalDong.searchable()).isTrue();
            assertThat(both.nameWords()).isEmpty();
            assertThat(both.searchable()).isTrue();
        }

        @Test
        @DisplayName("서로 맞지 않는 지역 단어는 검색할 수 없음")
        void 서로_맞지_않는_지역_단어는_검색할_수_없음() {
            // when & then
            assertThat(PARSER.parse("마포구 은평구").searchable()).isFalse();
            assertThat(PARSER.parse("망원동 서교동").searchable()).isFalse();
            assertThat(PARSER.parse("은평구 망원동").searchable()).isFalse();
        }

        @Test
        @DisplayName("1글자 단어는 지역 단어가 되지 않고 이름 단어가 됨")
        void 한_글자_단어는_지역_단어가_되지_않고_이름_단어가_됨() {
            // when
            SearchCondition condition = PARSER.parse("중");

            // then
            assertThat(condition.region()).isEqualTo(RegionFilter.absent());
            assertThat(condition.nameWords()).containsExactly("중");
        }
    }

    @Nested
    @DisplayName("이름 단어")
    class Name {

        @Test
        @DisplayName("2자 이상 단어는 영문자가 있어도 FULLTEXT 단어이고 이름 단어에도 포함함")
        void 두_자_이상_단어는_영문자가_있어도_FULLTEXT_단어이고_이름_단어에도_포함함() {
            // when
            SearchCondition condition = PARSER.parse("래미안 A동 hill");

            // then
            assertThat(condition.fulltextWords()).containsExactly("래미안", "A동", "hill");
            assertThat(condition.nameWords()).containsExactly("래미안", "A동", "hill");
            assertThat(condition.searchable()).isTrue();
        }

        @Test
        @DisplayName("1자 단어는 이름 단어로만 분류함")
        void 한_자_단어는_이름_단어로만_분류함() {
            // when
            SearchCondition condition = PARSER.parse("푸른 가");

            // then
            assertThat(condition.fulltextWords()).containsExactly("푸른");
            assertThat(condition.nameWords()).containsExactly("푸른", "가");
        }

        @Test
        @DisplayName("1자 단어만 있으면 검색할 수 없음")
        void 한_자_단어만_있으면_검색할_수_없음() {
            // when
            SearchCondition condition = PARSER.parse("가");

            // then
            assertThat(condition.nameWords()).containsExactly("가");
            assertThat(condition.searchable()).isFalse();
        }
    }

    @Nested
    @DisplayName("단어 정리")
    class Cleaning {

        @Test
        @DisplayName("공백이 여러 개여도 단어로 나누고 중복 단어를 제거함")
        void 공백이_여러_개여도_단어로_나누고_중복_단어를_제거함() {
            // when
            SearchCondition condition = PARSER.parse("  푸른빌라   하늘빌라 \t 푸른빌라 ");

            // then
            assertThat(condition.fulltextWords()).containsExactly("푸른빌라", "하늘빌라");
        }

        @Test
        @DisplayName("큰따옴표를 제거하고 문자와 숫자가 없는 단어를 삭제함")
        void 큰따옴표를_제거하고_문자와_숫자가_없는_단어를_삭제함() {
            // when
            SearchCondition condition = PARSER.parse("\"푸른빌라\" - () \"\" 하늘빌라");

            // then
            assertThat(condition.fulltextWords()).containsExactly("푸른빌라", "하늘빌라");
            assertThat(condition.nameWords()).containsExactly("푸른빌라", "하늘빌라");
        }
    }
}
