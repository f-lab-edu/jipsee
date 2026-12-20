package kr.jipsee.law.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import kr.jipsee.TestcontainersConfiguration;
import kr.jipsee.law.dto.LawArticleKey;
import kr.jipsee.law.dto.LawArticleRow;
import kr.jipsee.law.dto.LawArticlesResult;
import kr.jipsee.law.dto.LawDocument;
import kr.jipsee.law.dto.LawTocEntry;
import kr.jipsee.law.dto.LawVersion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class LawServiceTest {
    private static final LocalDateTime LOADED_AT = LocalDateTime.of(2026, 12, 20, 4, 0);
    private static final LocalDate EFFECTIVE_DATE = LocalDate.of(2026, 1, 2);

    @Autowired
    LawService lawService;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("delete from law_article");
        jdbcTemplate.update("delete from law");
    }

    private void load(String lawId, String name, LawArticleRow... articles) {
        lawService.replace(
                new LawDocument(lawId, name, lawId + "2025100121065", EFFECTIVE_DATE, List.of(articles)), LOADED_AT);
    }

    @Nested
    @DisplayName("목차 조회")
    class FindToc {

        @Test
        @DisplayName("제목이 빈 삭제 조문을 빼고 법령 ID, 조문 번호, 가지번호 순으로 반환함")
        void 제목이_빈_삭제_조문을_빼고_법령_ID_조문_번호_가지번호_순으로_반환함() {
            load("004950", "시행령", new LawArticleRow(1, 0, "목적", "제1조(목적)"));
            load(
                    "001248",
                    "주택임대차보호법",
                    new LawArticleRow(6, 3, "계약갱신 요구 등", "제6조의3"),
                    new LawArticleRow(5, 0, "", "제5조 삭제 <1989.12.30>"),
                    new LawArticleRow(3, 0, "대항력 등", "제3조"),
                    new LawArticleRow(3, 2, "보증금의 회수", "제3조의2"));

            List<LawTocEntry> toc = lawService.findToc();

            assertThat(toc)
                    .extracting(
                            LawTocEntry::lawId,
                            LawTocEntry::lawName,
                            LawTocEntry::articleNumber,
                            LawTocEntry::branchNumber,
                            LawTocEntry::title)
                    .containsExactly(
                            tuple("001248", "주택임대차보호법", 3, 0, "대항력 등"),
                            tuple("001248", "주택임대차보호법", 3, 2, "보증금의 회수"),
                            tuple("001248", "주택임대차보호법", 6, 3, "계약갱신 요구 등"),
                            tuple("004950", "시행령", 1, 0, "목적"));
        }
    }

    @Nested
    @DisplayName("조문 조회")
    class FindArticles {

        @Test
        @DisplayName("중복을 제거하고 없는 키는 missingKeys로 반환하며 조문 표기는 제N조의M 형식이고 시행일은 LocalDate임")
        void 중복을_제거하고_없는_키는_missingKeys로_반환하며_조문_표기는_제N조의M_형식이고_시행일은_LocalDate임() {
            load(
                    "001248",
                    "주택임대차보호법",
                    new LawArticleRow(6, 3, "계약갱신 요구 등", "제6조의3 본문"),
                    new LawArticleRow(3, 0, "대항력 등", "제3조 본문"));
            LawArticleKey sixThree = new LawArticleKey("001248", 6, 3);
            LawArticleKey missing = new LawArticleKey("001248", 99, 0);

            LawArticlesResult result =
                    lawService.findArticles(List.of(sixThree, sixThree, missing, new LawArticleKey("001248", 3, 0)));

            assertThat(result.found()).isTrue();
            assertThat(result.articles())
                    .extracting("lawName", "articleLabel", "title", "content", "effectiveDate")
                    .containsExactly(
                            tuple("주택임대차보호법", "제6조의3", "계약갱신 요구 등", "제6조의3 본문", EFFECTIVE_DATE),
                            tuple("주택임대차보호법", "제3조", "대항력 등", "제3조 본문", EFFECTIVE_DATE));
            assertThat(result.missingKeys()).containsExactly(missing);
            assertThat(result.rejectedKeys()).isEmpty();
        }

        @Test
        @DisplayName("중복을 제거한 키가 6개이면 조회하지 않고 found false와 요청한 키 전체를 거부한 키 목록으로 반환함")
        void 중복을_제거한_키가_6개이면_조회하지_않고_found_false와_요청한_키_전체를_거부한_키_목록으로_반환함() {
            load("001248", "주택임대차보호법", new LawArticleRow(1, 0, "목적", "제1조"));
            List<LawArticleKey> keys = List.of(
                    new LawArticleKey("001248", 1, 0),
                    new LawArticleKey("001248", 2, 0),
                    new LawArticleKey("001248", 3, 0),
                    new LawArticleKey("001248", 4, 0),
                    new LawArticleKey("001248", 5, 0),
                    new LawArticleKey("001248", 6, 0));

            LawArticlesResult result = lawService.findArticles(keys);

            assertThat(result.found()).isFalse();
            assertThat(result.articles()).isEmpty();
            assertThat(result.rejectedKeys()).containsExactlyElementsOf(keys);
        }
    }

    @Nested
    @DisplayName("법령 교체")
    class Replace {

        @Test
        @DisplayName("이미 있는 법령을 다시 적재하면 기존 조문을 지우고 새 조문으로 교체하며 법령 행을 갱신함")
        void 이미_있는_법령을_다시_적재하면_기존_조문을_지우고_새_조문으로_교체하며_법령_행을_갱신함() {
            load(
                    "001248",
                    "주택임대차보호법",
                    new LawArticleRow(3, 0, "대항력 등", "제3조 이전 본문"),
                    new LawArticleRow(4, 0, "보증금 월차임 전환", "제4조 이전 본문"));
            LocalDateTime reloadedAt = LOADED_AT.plusDays(1);

            lawService.replace(
                    new LawDocument(
                            "001248",
                            "주택임대차보호법(개정)",
                            "001248" + "2026010199999",
                            LocalDate.of(2026, 7, 1),
                            List.of(new LawArticleRow(3, 0, "대항력 등", "제3조 개정 본문"))),
                    reloadedAt);

            assertThat(jdbcTemplate
                            .queryForList("select count(*) as c from law")
                            .get(0))
                    .containsEntry("c", 1L);
            Map<String, Object> law = jdbcTemplate.queryForMap(
                    "select name, law_key, effective_date, loaded_at from law where id = '001248'");
            assertThat(law)
                    .containsEntry("name", "주택임대차보호법(개정)")
                    .containsEntry("law_key", "0012482026010199999")
                    .containsEntry("effective_date", "20260701")
                    .containsEntry("loaded_at", reloadedAt);
            assertThat(jdbcTemplate.queryForList(
                            "select article_number, branch_number, content from law_article where law_id = '001248'"))
                    .extracting(
                            row -> row.get("article_number"),
                            row -> row.get("branch_number"),
                            row -> row.get("content"))
                    .containsExactly(tuple(3, 0, "제3조 개정 본문"));
        }
    }

    @Nested
    @DisplayName("저장된 버전 조회")
    class FindStored {

        @Test
        @DisplayName("저장된 법령은 law_key와 LocalDate 시행일로 변환해 반환하고 없는 법령은 빈 값을 반환함")
        void 저장된_법령은_law_key와_LocalDate_시행일로_변환해_반환하고_없는_법령은_빈_값을_반환함() {
            load("001248", "주택임대차보호법", new LawArticleRow(1, 0, "목적", "제1조"));

            assertThat(lawService.findStored("001248")).contains(new LawVersion("0012482025100121065", EFFECTIVE_DATE));
            assertThat(lawService.findStored("999999")).isEmpty();
        }
    }
}
