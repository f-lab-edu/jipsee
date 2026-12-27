package kr.jipsee.chat.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import kr.jipsee.chat.dto.ChatBuildingLink;
import kr.jipsee.chat.dto.ChatSource;
import kr.jipsee.chat.dto.ChatSources;
import kr.jipsee.chat.dto.ToolCallRecord;
import kr.jipsee.deal.dto.BuildingInfo;
import kr.jipsee.deal.dto.BuildingKey;
import kr.jipsee.deal.dto.DataSourceStatus;
import kr.jipsee.deal.service.CollectStatusService;
import kr.jipsee.law.dto.LawArticleView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ChatSourceGeneratorTest {

    @Mock
    CollectStatusService collectStatusService;

    ChatSourceGenerator generator;

    @BeforeEach
    void setUp() {
        generator = new ChatSourceGenerator(collectStatusService);
    }

    private static LawArticleView article(String label) {
        return new LawArticleView("001248", "주택임대차보호법", label, "제목", "내용", LocalDate.of(2025, 1, 1));
    }

    private static BuildingInfo building(String id, String name, String address) {
        String[] parts = id.split("-", 3);
        return new BuildingInfo(new BuildingKey(parts[0], parts[1], parts[2]), name, address, List.of(), List.of());
    }

    @Test
    @DisplayName("답변에 표기된 조문만 법령 출처로 만들고 제6조는 제6조의3과 구분함")
    void 답변에_표기된_조문만_법령_출처로_만들고_제6조는_제6조의3과_구분함() {
        ToolCallRecord[] records = {
            ToolCallRecord.getLawArticles(List.of(article("제6조"), article("제6조의3"), article("제3조")))
        };

        ChatSources result = generator.generate(records, "갱신 요구는 (주택임대차보호법 제6조의3 제1항)에 따라 가능해요.");

        assertThat(result.sources())
                .containsExactly(new ChatSource(
                        "주택임대차보호법 제6조의3", "법제처, 2025년 1월 1일 시행", "https://www.law.go.kr/법령/주택임대차보호법/제6조의3"));
    }

    @Test
    @DisplayName("답변에 제6조만 표기되면 제6조의3은 출처로 만들지 않음")
    void 답변에_제6조만_표기되면_제6조의3은_출처로_만들지_않음() {
        ToolCallRecord[] records = {ToolCallRecord.getLawArticles(List.of(article("제6조"), article("제6조의3")))};

        ChatSources result = generator.generate(records, "갱신은 (주택임대차보호법 제6조 제1항)에 따라요.");

        assertThat(result.sources()).extracting(ChatSource::label).containsExactly("주택임대차보호법 제6조");
    }

    @Test
    @DisplayName("조문 표기 뒤의 조사 의는 가지번호로 보지 않음")
    void 조문_표기_뒤의_조사_의는_가지번호로_보지_않음() {
        ToolCallRecord[] records = {ToolCallRecord.getLawArticles(List.of(article("제6조"), article("제3조")))};

        ChatSources result = generator.generate(records, "주택임대차보호법 제6조의 내용은 갱신에 관한 것이에요.");

        assertThat(result.sources()).extracting(ChatSource::label).containsExactly("주택임대차보호법 제6조");
    }

    @Test
    @DisplayName("본문에 일치하는 표기가 없으면 조회한 조문 전체를 출처로 만듦")
    void 본문에_일치하는_표기가_없으면_조회한_조문_전체를_출처로_만듦() {
        ToolCallRecord[] records = {ToolCallRecord.getLawArticles(List.of(article("제6조"), article("제3조")))};

        ChatSources result = generator.generate(records, "관련 조문을 참고하세요.");

        assertThat(result.sources()).extracting(ChatSource::label).containsExactly("주택임대차보호법 제6조", "주택임대차보호법 제3조");
    }

    @Test
    @DisplayName("건물 조회나 주변 거래 조회가 있으면 실거래 출처를 전월세 기준 월과 함께 만듦")
    void 건물_조회나_주변_거래_조회가_있으면_실거래_출처를_전월세_기준_월과_함께_만듦() {
        given(collectStatusService.findAll())
                .willReturn(List.of(new DataSourceStatus("RENT_DEAL", YearMonth.of(2026, 11))));

        ChatSources result = generator.generate(new ToolCallRecord[] {ToolCallRecord.getNearbyDeals()}, "답변");

        assertThat(result.sources()).containsExactly(new ChatSource("출처: 국토교통부 실거래가", "2026년 11월 기준", null));
    }

    @Test
    @DisplayName("거래 조회와 법령 조회가 없으면 출처가 없음")
    void 거래_조회와_법령_조회가_없으면_출처가_없음() {
        ChatSources result = generator.generate(new ToolCallRecord[] {ToolCallRecord.searchBuildings()}, "답변");

        assertThat(result.sources()).isEmpty();
        assertThat(result.buildings()).isEmpty();
    }

    @Test
    @DisplayName("이름이나 주소가 본문에 나오는 건물만 최대 3개까지 링크로 만들고 이름이 없으면 주소를 씀")
    void 이름이나_주소가_본문에_나오는_건물만_최대_3개까지_링크로_만들고_이름이_없으면_주소를_씀() {
        given(collectStatusService.findAll())
                .willReturn(List.of(new DataSourceStatus("RENT_DEAL", YearMonth.of(2026, 11))));
        ToolCallRecord[] records = {
            ToolCallRecord.getBuilding(building("11110-청운동-1-1", "가빌", "서울 종로구 청운동 1-1")),
            ToolCallRecord.getBuilding(building("11110-청운동-2-2", null, "서울 종로구 청운동 2-2")),
            ToolCallRecord.getBuilding(building("11110-청운동-3-3", "다빌", "서울 종로구 청운동 3-3")),
            ToolCallRecord.getBuilding(building("11110-청운동-4-4", "라빌", "서울 종로구 청운동 4-4")),
            ToolCallRecord.getBuilding(building("11110-청운동-5-5", "마빌", "서울 종로구 청운동 5-5")),
        };

        ChatSources result = generator.generate(records, "가빌, 서울 종로구 청운동 2-2, 다빌, 라빌 비교예요.");

        assertThat(result.buildings())
                .containsExactly(
                        new ChatBuildingLink("11110-청운동-1-1", "가빌"),
                        new ChatBuildingLink("11110-청운동-2-2", "서울 종로구 청운동 2-2"),
                        new ChatBuildingLink("11110-청운동-3-3", "다빌"));
    }
}
