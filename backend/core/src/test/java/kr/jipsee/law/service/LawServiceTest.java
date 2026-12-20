package kr.jipsee.law.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import kr.jipsee.TestcontainersConfiguration;
import kr.jipsee.law.dto.LawArticleKey;
import kr.jipsee.law.dto.LawArticleRow;
import kr.jipsee.law.dto.LawArticlesResult;
import kr.jipsee.law.dto.LawDocument;
import kr.jipsee.law.dto.LawTocEntry;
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
class LawServiceTest {
    private static final LocalDateTime LOADED_AT = LocalDateTime.of(2026, 12, 20, 4, 0);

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
                new LawDocument(lawId, name, lawId + "2025100121065", LocalDate.of(2026, 1, 2), List.of(articles)),
                LOADED_AT);
    }

    @Test
    @DisplayName("목차 조회는 제목이 빈 삭제 조문을 빼고 법령 ID, 조문 번호, 가지번호 순으로 반환함")
    void 목차_조회는_제목이_빈_삭제_조문을_빼고_법령_ID_조문_번호_가지번호_순으로_반환함() {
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

    @Test
    @DisplayName("조문 조회는 중복을 제거하고 없는 키는 missingKeys로 반환하며 조문 표기는 제N조의M 형식임")
    void 조문_조회는_중복을_제거하고_없는_키는_missingKeys로_반환하며_조문_표기는_제N조의M_형식임() {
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
                        tuple("주택임대차보호법", "제6조의3", "계약갱신 요구 등", "제6조의3 본문", "20260102"),
                        tuple("주택임대차보호법", "제3조", "대항력 등", "제3조 본문", "20260102"));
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
