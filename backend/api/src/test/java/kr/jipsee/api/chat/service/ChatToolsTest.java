package kr.jipsee.api.chat.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;
import kr.jipsee.api.chat.dto.LawArticleKeyArgument;
import kr.jipsee.chat.dto.ToolCallRecord;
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
import kr.jipsee.law.dto.LawArticleKey;
import kr.jipsee.law.dto.LawArticleView;
import kr.jipsee.law.dto.LawArticlesResult;
import kr.jipsee.law.service.LawService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.FileSystemResource;
import tools.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class ChatToolsTest {

    static final String ID = "11110-청운동-1-1";

    @Mock
    BuildingSearchService buildingSearchService;

    @Mock
    BuildingService buildingService;

    @Mock
    LawService lawService;

    ChatTools tools;

    @BeforeEach
    void setUp() {
        tools = new ChatTools(buildingSearchService, buildingService, lawService);
    }

    @Test
    @DisplayName("건물 조회 결과의 거래 금액을 억과 만원 문자열로 만들어 반환함")
    void 건물_조회_결과의_거래_금액을_억과_만원_문자열로_만들어_반환함() {
        BuildingKey key = new BuildingKey("11110", "청운동", "1-1");
        GroupDeal deal = new GroupDeal(
                1L, YearMonth.of(2026, 10), DealType.WOLSE, ContractType.NEW, new BigDecimal("59.9"), 24000, 70, false);
        given(buildingService.find(key))
                .willReturn(new BuildingInfo(key, "집씨빌", "서울 종로구 청운동 1-1", List.of(deal), List.of()));

        ChatTools.BuildingResult result = tools.getBuilding(ID);

        assertThat(result.found()).isTrue();
        assertThat(result.deals()).singleElement().satisfies(view -> {
            assertThat(view.amount()).isEqualTo("2억 4,000만원");
            assertThat(view.monthlyRent()).isEqualTo("70만원");
        });
        assertThat(tools.records()).extracting(ToolCallRecord::tool).containsExactly(ToolCallRecord.GET_BUILDING);
    }

    @Test
    @DisplayName("없는 건물이나 잘못된 건물 id는 예외 없이 found false를 반환하고 조회 기록을 남기지 않음")
    void 없는_건물이나_잘못된_건물_id는_예외_없이_found_false를_반환하고_조회_기록을_남기지_않음() {
        given(buildingService.find(new BuildingKey("11110", "청운동", "1-1")))
                .willThrow(new BusinessException(ErrorCode.BUILDING_NOT_FOUND));

        assertThat(tools.getBuilding(ID).found()).isFalse();
        assertThat(tools.getBuilding("잘못된-id").found()).isFalse();
        assertThat(tools.records()).isEmpty();
    }

    @Test
    @DisplayName("건물 검색은 상위 5개 건물만 반환함")
    void 건물_검색은_상위_5개_건물만_반환함() {
        List<DealGroupSummary> summaries = IntStream.rangeClosed(1, 7)
                .mapToObj(i -> new DealGroupSummary(
                        new BuildingKey("11110", "청운동", i + "-1"), "빌" + i, "주소" + i, YearMonth.of(2026, 10)))
                .toList();
        given(buildingSearchService.search("청운동", 0)).willReturn(new DealGroupSearchPage(summaries, true));

        ChatTools.SearchResult result = tools.searchBuildings("청운동");

        assertThat(result.buildings()).hasSize(5);
        assertThat(result.buildings().get(0).id()).isEqualTo("11110-청운동-1-1");
    }

    @Test
    @DisplayName("주변 거래 조회는 허용하지 않는 기간과 유형이면 서비스를 호출하지 않고 found false를 반환함")
    void 주변_거래_조회는_허용하지_않는_기간과_유형이면_서비스를_호출하지_않고_found_false를_반환함() {
        assertThat(tools.getNearbyDeals(ID, 7, "jeonse").found()).isFalse();
        assertThat(tools.getNearbyDeals(ID, 6, "sale").found()).isFalse();

        then(buildingService).should(never()).findNearbyDeals(any(), anyInt(), anyBoolean(), anyInt());
    }

    @Test
    @DisplayName("주변 거래 조회는 금액을 문자열로 만들어 반환하고 조회 기록을 남김")
    void 주변_거래_조회는_금액을_문자열로_만들어_반환하고_조회_기록을_남김() {
        BuildingKey key = new BuildingKey("11110", "청운동", "1-1");
        NearbyDealItem item = new NearbyDealItem(
                1L,
                ID,
                DealType.JEONSE,
                "집씨빌",
                YearMonth.of(2026, 10),
                ContractType.RENEWAL,
                new BigDecimal("59.9"),
                30000,
                null);
        given(buildingService.findNearbyDeals(key, 12, true, 0)).willReturn(new NearbyDeals(List.of(item), false, 1));

        ChatTools.NearbyResult result = tools.getNearbyDeals(ID, 12, "jeonse");

        assertThat(result.found()).isTrue();
        assertThat(result.deals())
                .singleElement()
                .extracting(ChatTools.NearbyDealView::amount)
                .isEqualTo("3억");
        assertThat(tools.records()).extracting(ToolCallRecord::tool).containsExactly(ToolCallRecord.GET_NEARBY_DEALS);
    }

    @Test
    @DisplayName("주변 거래 조회에 기간이 없으면 found false를 반환함")
    void 주변_거래_조회에_기간이_없으면_found_false를_반환함() {
        assertThat(tools.getNearbyDeals("11110-청운동-1-1", null, "jeonse").found())
                .isFalse();
    }

    @Test
    @DisplayName("법령 조회는 목차의 키로 원문을 반환하고 조회한 조문을 기록함")
    void 법령_조회는_목차의_키로_원문을_반환하고_조회한_조문을_기록함() {
        List<LawArticleKey> keys = List.of(new LawArticleKey("001248", 6, 3));
        LawArticleView view =
                new LawArticleView("001248", "주택임대차보호법", "제6조의3", "계약갱신 요구 등", "원문", LocalDate.of(2025, 1, 1));
        LawArticlesResult found = new LawArticlesResult(true, List.of(view), List.of(), List.of());
        given(lawService.findArticles(keys)).willReturn(found);

        LawArticlesResult result = tools.getLawArticles(List.of(new LawArticleKeyArgument("001248", 6, 3)));

        assertThat(result).isSameAs(found);
        assertThat(tools.records()).singleElement().satisfies(toolCall -> {
            assertThat(toolCall.tool()).isEqualTo(ToolCallRecord.GET_LAW_ARTICLES);
            assertThat(toolCall.articles()).containsExactly(view);
        });
    }

    @Test
    @DisplayName("법령 도구 스키마는 키 세 필드가 필수이고 lawId는 저장 대상 법령 4개의 enum임")
    void 법령_도구_스키마는_키_세_필드가_필수이고_lawId는_저장_대상_법령_4개의_enum임() {
        String schema = Arrays.stream(ToolCallbacks.from(new ChatTools(null, null, null)))
                .map(ToolCallback::getToolDefinition)
                .filter(definition -> definition.name().equals("get_law_articles"))
                .findFirst()
                .orElseThrow()
                .inputSchema();
        String expected = """
                {"$schema":"https://json-schema.org/draft/2020-12/schema","type":"object","properties":{"keys":{"type":"array",\
                "items":{"type":"object","properties":{"articleNumber":{"type":"integer","format":"int32"},\
                "branchNumber":{"type":"integer","format":"int32"},\
                "lawId":{"type":"string","enum":["001248","004950","014450","001706"]}},\
                "required":["articleNumber","branchNumber","lawId"],"additionalProperties":false},\
                "description":"조문 키 목록(최대 5개)"}},"required":["keys"],"additionalProperties":false}""";
        ObjectMapper mapper = new ObjectMapper();

        assertThat(mapper.readTree(schema)).isEqualTo(mapper.readTree(expected));
    }

    @Test
    @DisplayName("도구 스키마의 법령 ID는 batch의 수집 대상 법령 ID와 같음")
    void 도구_스키마의_법령_ID는_batch의_수집_대상_법령_ID와_같음() throws Exception {
        PropertySource<?> batch = new YamlPropertySourceLoader()
                .load("batch", new FileSystemResource("../batch/src/main/resources/application.yml"))
                .getFirst();
        List<Object> targets = IntStream.iterate(0, index -> index + 1)
                .mapToObj(index -> batch.getProperty("jipsee.law.targets[" + index + "].id"))
                .takeWhile(Objects::nonNull)
                .toList();
        Schema schema = LawArticleKeyArgument.class
                .getRecordComponents()[0]
                .getAccessor()
                .getAnnotation(Schema.class);

        assertThat(targets).containsExactly((Object[]) schema.allowableValues());
    }
}
