package kr.jipsee.batch.law.client;

import static kr.jipsee.batch.law.client.FakeLawApi.article;
import static kr.jipsee.batch.law.client.FakeLawApi.body;
import static kr.jipsee.batch.law.client.FakeLawApi.item;
import static kr.jipsee.batch.law.client.FakeLawApi.paragraph;
import static kr.jipsee.batch.law.client.FakeLawApi.subItem;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.tuple;

import java.time.LocalDate;
import kr.jipsee.batch.law.LawProperties.LawTarget;
import kr.jipsee.law.dto.LawArticleRow;
import kr.jipsee.law.dto.LawDocument;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LawXmlParserTest {

    private static final String ID = "001248";
    private static final String KEY = FakeLawApi.lawKey(ID);
    private static final LawTarget ALL = new LawTarget(ID, null, null);

    private static LawDocument parse(LawTarget target, String key, String articles) {
        return LawXmlParser.parse(body(target.id(), key, articles), target);
    }

    @Test
    @DisplayName("조문 행만 저장하고 가지번호가 없으면 0이며 조문내용 뒤에 항, 호, 목 본문을 줄바꿈으로 이어 붙임")
    void 조문_행만_저장하고_가지번호가_없으면_0이며_조문내용_뒤에_항_호_목_본문을_줄바꿈으로_이어_붙임() {
        String articles = article(1, 0, "전문", "", "제1장 총칙", "")
                + article(1, 0, "조문", " 목적 ", "제1조(목적) 이 법은 목적을 정한다.", "")
                + article(
                        3,
                        2,
                        "조문",
                        "보증금의 회수",
                        "제3조의2(보증금의 회수)",
                        paragraph("①", "① 첫째 항 <개정 2013.8.13>", "")
                                + paragraph("②", "② 둘째 항", item("1.", "1. 호", subItem("가.", "가. 목"))));

        LawDocument document = parse(ALL, KEY, articles);

        assertThat(document.lawId()).isEqualTo(ID);
        assertThat(document.name()).isEqualTo("테스트법령 001248");
        assertThat(document.lawKey()).isEqualTo(KEY);
        assertThat(document.effectiveDate()).isEqualTo(LocalDate.of(2026, 1, 2));
        assertThat(document.articles())
                .containsExactly(
                        new LawArticleRow(1, 0, "목적", "제1조(목적) 이 법은 목적을 정한다."),
                        new LawArticleRow(
                                3, 2, "보증금의 회수", "제3조의2(보증금의 회수)\n① 첫째 항 <개정 2013.8.13>\n② 둘째 항\n1. 호\n가. 목"));
    }

    @Test
    @DisplayName("범위가 있으면 범위 안의 조문만 저장하고 삭제 조문은 원문 그대로 제목이 빈 값임")
    void 범위가_있으면_범위_안의_조문만_저장하고_삭제_조문은_원문_그대로_제목이_빈_값임() {
        LawTarget target = new LawTarget(ID, 618, 620);
        String articles = article(617, 0, "조문", "앞", "제617조", "")
                + article(618, 0, "전문", "", "제7절 임대차", "")
                + article(618, 0, "조문", "임대차의 의의", "제618조(임대차의 의의)", "")
                + article(619, 0, "조문", "", "제619조 삭제 <2016.1.6>", "")
                + article(620, 0, "조문", "뒤", "제620조(뒤)", "")
                + article(621, 0, "조문", "범위 밖", "제621조", "");

        LawDocument document = parse(target, KEY, articles);

        assertThat(document.articles())
                .extracting(LawArticleRow::articleNumber, LawArticleRow::title, LawArticleRow::content)
                .containsExactly(
                        tuple(618, "임대차의 의의", "제618조(임대차의 의의)"),
                        tuple(619, "", "제619조 삭제 <2016.1.6>"),
                        tuple(620, "뒤", "제620조(뒤)"));
    }

    private static void assertFails(Runnable parsing) {
        Throwable thrown = catchThrowable(parsing::run);

        assertThat(thrown).isInstanceOf(LawApiException.class);
    }

    @Test
    @DisplayName("선택된 조문이 없으면 실패함")
    void 선택된_조문이_없으면_실패함() {
        assertFails(() -> parse(ALL, KEY, article(1, 0, "전문", "", "제1장", "")));
    }

    @Test
    @DisplayName("범위의 첫 조문이 응답에 없으면 실패함")
    void 범위의_첫_조문이_응답에_없으면_실패함() {
        assertFails(() -> parse(new LawTarget(ID, 618, 654), KEY, article(1, 0, "조문", "목적", "제1조", "")));
    }

    @Test
    @DisplayName("조문 키가 중복되면 실패함")
    void 조문_키가_중복되면_실패함() {
        String one = article(1, 0, "조문", "목적", "제1조", "");

        assertFails(() -> parse(ALL, KEY, one + one));
    }

    @Test
    @DisplayName("응답의 법령 ID가 요청한 법령 ID와 다르면 실패함")
    void 응답의_법령_ID가_요청한_법령_ID와_다르면_실패함() {
        String one = article(1, 0, "조문", "목적", "제1조", "");

        assertFails(() -> LawXmlParser.parse(body("004950", FakeLawApi.lawKey("004950"), one), ALL));
    }

    @Test
    @DisplayName("법령키 앞 6자리가 법령 ID와 다르면 실패함")
    void 법령키_앞_6자리가_법령_ID와_다르면_실패함() {
        String one = article(1, 0, "조문", "목적", "제1조", "");

        assertFails(() -> parse(ALL, FakeLawApi.lawKey("004950"), one));
    }

    @Test
    @DisplayName("조문 제목이 컬럼 길이를 넘으면 실패함")
    void 조문_제목이_컬럼_길이를_넘으면_실패함() {
        String tooLong = article(1, 0, "조문", "가".repeat(101), "제1조", "");

        assertFails(() -> parse(ALL, KEY, tooLong));
    }
}
