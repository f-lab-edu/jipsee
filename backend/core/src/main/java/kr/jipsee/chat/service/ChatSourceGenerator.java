package kr.jipsee.chat.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import kr.jipsee.chat.dto.ChatBuildingLink;
import kr.jipsee.chat.dto.ChatSource;
import kr.jipsee.chat.dto.ChatSources;
import kr.jipsee.chat.dto.ToolCallRecord;
import kr.jipsee.deal.dto.BuildingInfo;
import kr.jipsee.deal.dto.CollectSource;
import kr.jipsee.deal.dto.DataSourceStatus;
import kr.jipsee.deal.service.CollectStatusService;
import kr.jipsee.law.dto.LawArticleView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ChatSourceGenerator {

    private static final String DEAL_SOURCE_LABEL = "출처: 국토교통부 실거래가";
    private static final String LAW_URL_PREFIX = "https://www.law.go.kr/법령/";
    private static final Pattern BRANCH_SUFFIX = Pattern.compile("^의\\d", Pattern.CANON_EQ);
    private static final int MAX_BUILDING_LINKS = 3;

    private final CollectStatusService collectStatusService;

    public ChatSources generate(ToolCallRecord[] records, String answer) {
        List<ChatSource> sources = new ArrayList<>(lawSources(records, answer));
        if (usedDeals(records)) {
            sources.add(new ChatSource(DEAL_SOURCE_LABEL, baseMonthLabel(), null));
        }
        return new ChatSources(sources, buildingLinks(records, answer));
    }

    private List<ChatSource> lawSources(ToolCallRecord[] records, String answer) {
        Map<String, LawArticleView> queried = new LinkedHashMap<>();
        for (ToolCallRecord toolCall : records) {
            for (LawArticleView article : toolCall.articles()) {
                queried.putIfAbsent(article.lawId() + "/" + article.articleLabel(), article);
            }
        }
        List<LawArticleView> cited = queried.values().stream()
                .filter(article -> isCited(article, answer))
                .toList();
        return (cited.isEmpty() ? queried.values().stream().toList() : cited)
                .stream().map(ChatSourceGenerator::toLawSource).toList();
    }

    private static boolean isCited(LawArticleView article, String answer) {
        String citation = article.lawName() + " " + article.articleLabel();
        int from = answer.indexOf(citation);
        while (from >= 0) {
            int end = from + citation.length();
            if (!BRANCH_SUFFIX.matcher(answer.substring(end)).find()) {
                return true;
            }
            from = answer.indexOf(citation, from + 1);
        }
        return false;
    }

    private static ChatSource toLawSource(LawArticleView article) {
        LocalDate date = article.effectiveDate();
        String baseLabel =
                "법제처, " + date.getYear() + "년 " + date.getMonthValue() + "월 " + date.getDayOfMonth() + "일 시행";
        return new ChatSource(
                article.lawName() + " " + article.articleLabel(),
                baseLabel,
                LAW_URL_PREFIX + article.lawName() + "/" + article.articleLabel());
    }

    private static boolean usedDeals(ToolCallRecord[] records) {
        for (ToolCallRecord toolCall : records) {
            if (ToolCallRecord.GET_BUILDING.equals(toolCall.tool())
                    || ToolCallRecord.GET_NEARBY_DEALS.equals(toolCall.tool())) {
                return true;
            }
        }
        return false;
    }

    private String baseMonthLabel() {
        YearMonth month = collectStatusService.findAll().stream()
                .filter(status -> CollectSource.RENT_DEAL.equals(status.source()))
                .map(DataSourceStatus::baseMonth)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("collect_status에 RENT_DEAL 행이 없습니다."));
        return month.getYear() + "년 " + month.getMonthValue() + "월 기준";
    }

    private static List<ChatBuildingLink> buildingLinks(ToolCallRecord[] records, String answer) {
        Map<String, ChatBuildingLink> links = new LinkedHashMap<>();
        for (ToolCallRecord toolCall : records) {
            BuildingInfo building = toolCall.building();
            if (building == null || links.containsKey(building.key().id()) || !mentioned(building, answer)) {
                continue;
            }
            String name = building.name() != null ? building.name() : building.address();
            links.put(building.key().id(), new ChatBuildingLink(building.key().id(), name));
        }
        return links.values().stream().limit(MAX_BUILDING_LINKS).toList();
    }

    private static boolean mentioned(BuildingInfo building, String answer) {
        return (building.name() != null && answer.contains(building.name())) || answer.contains(building.address());
    }
}
