package kr.jipsee.api.chat.service;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import kr.jipsee.api.chat.dto.LawArticleKeyArgument;
import kr.jipsee.chat.dto.ToolCallRecord;
import kr.jipsee.deal.dto.BuildingInfo;
import kr.jipsee.deal.dto.BuildingKey;
import kr.jipsee.deal.dto.DealGroupSummary;
import kr.jipsee.deal.dto.DealType;
import kr.jipsee.deal.dto.GroupDeal;
import kr.jipsee.deal.dto.NearbyDealItem;
import kr.jipsee.deal.dto.NearbyDeals;
import kr.jipsee.deal.service.BuildingSearchService;
import kr.jipsee.deal.service.BuildingService;
import kr.jipsee.global.exception.BusinessException;
import kr.jipsee.law.dto.LawArticlesResult;
import kr.jipsee.law.service.LawService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

public class ChatTools {

    private static final int SEARCH_LIMIT = 5;
    private static final int DEAL_LIMIT = 20;
    private static final Set<Integer> PERIODS = Set.of(6, 12, 24);

    private final BuildingSearchService buildingSearchService;
    private final BuildingService buildingService;
    private final LawService lawService;
    private final List<ToolCallRecord> records = new CopyOnWriteArrayList<>();

    ChatTools(BuildingSearchService buildingSearchService, BuildingService buildingService, LawService lawService) {
        this.buildingSearchService = buildingSearchService;
        this.buildingService = buildingService;
        this.lawService = lawService;
    }

    public ToolCallRecord[] records() {
        return records.toArray(ToolCallRecord[]::new);
    }

    @Tool(name = "search_buildings", description = "검색어로 건물을 찾아 상위 5개의 건물 id, 이름, 주소, 최근 신규 전세 월을 반환한다")
    public SearchResult searchBuildings(@ToolParam(description = "건물 이름이나 주소 검색어") String keyword) {
        records.add(ToolCallRecord.searchBuildings());
        List<BuildingBrief> buildings = buildingSearchService.search(keyword, 0).buildings().stream()
                .limit(SEARCH_LIMIT)
                .map(ChatTools::toBrief)
                .toList();
        return new SearchResult(!buildings.isEmpty(), buildings);
    }

    @Tool(
            name = "get_building",
            description = "건물 id로 건물 기본 정보와 거래 목록(최근 20건)을 반환한다. 건물 id는 search_buildings 결과의 id를 그대로 쓴다")
    public BuildingResult getBuilding(@ToolParam(description = "건물 id") String buildingId) {
        Optional<BuildingInfo> info = find(buildingId);
        if (info.isEmpty()) {
            return BuildingResult.notFound();
        }
        records.add(ToolCallRecord.getBuilding(info.get()));
        return BuildingResult.of(info.get());
    }

    @Tool(name = "get_nearby_deals", description = "건물과 같은 법정동의 주변 전월세 거래를 최대 20건 반환한다. 금액은 문자열 그대로 답변에 쓴다")
    public NearbyResult getNearbyDeals(
            @ToolParam(description = "건물 id") String buildingId,
            @ToolParam(description = "조회 기간(개월). 6, 12, 24 중 하나") Integer period,
            @ToolParam(description = "거래 유형. jeonse 또는 wolse") String type) {
        Optional<BuildingKey> key = BuildingKey.parse(buildingId);
        boolean jeonse = DealType.JEONSE.code().equals(type);
        if (key.isEmpty()
                || period == null
                || !PERIODS.contains(period)
                || (!jeonse && !DealType.WOLSE.code().equals(type))) {
            return NearbyResult.notFound();
        }
        try {
            NearbyDeals deals = buildingService.findNearbyDeals(key.get(), period, jeonse, 0);
            records.add(ToolCallRecord.getNearbyDeals());
            return NearbyResult.of(key.get(), period, type, deals);
        } catch (BusinessException exception) {
            return NearbyResult.notFound();
        }
    }

    @Tool(
            name = "get_law_articles",
            description = "법령 목차의 키(lawId, articleNumber, branchNumber)로 조문 원문을 반환한다. 필요한 키를 최대 5개까지 한 번에 담아 호출한다")
    public LawArticlesResult getLawArticles(
            @ToolParam(description = "조문 키 목록(최대 5개)") List<LawArticleKeyArgument> keys) {
        LawArticlesResult result = lawService.findArticles(
                keys.stream().map(LawArticleKeyArgument::toKey).toList());
        records.add(ToolCallRecord.getLawArticles(result.articles()));
        return result;
    }

    private Optional<BuildingInfo> find(String buildingId) {
        Optional<BuildingKey> key = BuildingKey.parse(buildingId);
        if (key.isEmpty()) {
            return Optional.empty();
        }
        try {
            return Optional.of(buildingService.find(key.get()));
        } catch (BusinessException exception) {
            return Optional.empty();
        }
    }

    private static BuildingBrief toBrief(DealGroupSummary summary) {
        return new BuildingBrief(
                summary.key().id(), summary.name(), summary.lotAddress(), month(summary.latestNewJeonseMonth()));
    }

    private static String month(YearMonth month) {
        return month == null ? null : month.toString();
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record SearchResult(boolean found, List<BuildingBrief> buildings) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record BuildingBrief(String id, String name, String address, String latestNewJeonseMonth) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record BuildingResult(boolean found, String id, String name, String address, List<DealView> deals) {

        static BuildingResult notFound() {
            return new BuildingResult(false, null, null, null, null);
        }

        static BuildingResult of(BuildingInfo info) {
            return new BuildingResult(
                    true,
                    info.key().id(),
                    info.name(),
                    info.address(),
                    info.deals().stream().limit(DEAL_LIMIT).map(DealView::of).toList());
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record DealView(
            String month,
            String type,
            String contract,
            BigDecimal exclusiveArea,
            String amount,
            String monthlyRent,
            boolean cancelled) {

        static DealView of(GroupDeal deal) {
            return new DealView(
                    deal.month().toString(),
                    deal.type().code(),
                    deal.contract() == null ? null : deal.contract().code(),
                    deal.exclusiveArea(),
                    AmountFormatter.format(deal.amount()),
                    deal.monthlyRent() == null ? null : AmountFormatter.format(deal.monthlyRent()),
                    deal.cancelled());
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record NearbyResult(
            boolean found,
            String legalDongName,
            Integer periodMonths,
            String type,
            Long totalCount,
            List<NearbyDealView> deals) {

        static NearbyResult notFound() {
            return new NearbyResult(false, null, null, null, null, null);
        }

        static NearbyResult of(BuildingKey key, int period, String type, NearbyDeals deals) {
            return new NearbyResult(
                    true,
                    key.legalDongName(),
                    period,
                    type,
                    deals.totalCount(),
                    deals.deals().stream().map(NearbyDealView::of).toList());
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record NearbyDealView(
            String buildingId,
            String buildingName,
            String month,
            String contract,
            BigDecimal exclusiveArea,
            String amount,
            String monthlyRent) {

        static NearbyDealView of(NearbyDealItem item) {
            return new NearbyDealView(
                    item.buildingId(),
                    item.buildingName(),
                    item.month().toString(),
                    item.contract() == null ? null : item.contract().code(),
                    item.exclusiveArea(),
                    AmountFormatter.format(item.amount()),
                    item.monthlyRent() == null ? null : AmountFormatter.format(item.monthlyRent()));
        }
    }
}
