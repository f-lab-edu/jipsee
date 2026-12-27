package kr.jipsee.chat.dto;

import java.util.List;
import kr.jipsee.deal.dto.BuildingInfo;
import kr.jipsee.law.dto.LawArticleView;

public record ToolCallRecord(String tool, List<LawArticleView> articles, BuildingInfo building) {

    public static final String SEARCH_BUILDINGS = "search_buildings";
    public static final String GET_BUILDING = "get_building";
    public static final String GET_NEARBY_DEALS = "get_nearby_deals";
    public static final String GET_LAW_ARTICLES = "get_law_articles";

    public static ToolCallRecord searchBuildings() {
        return new ToolCallRecord(SEARCH_BUILDINGS, List.of(), null);
    }

    public static ToolCallRecord getBuilding(BuildingInfo building) {
        return new ToolCallRecord(GET_BUILDING, List.of(), building);
    }

    public static ToolCallRecord getNearbyDeals() {
        return new ToolCallRecord(GET_NEARBY_DEALS, List.of(), null);
    }

    public static ToolCallRecord getLawArticles(List<LawArticleView> articles) {
        return new ToolCallRecord(GET_LAW_ARTICLES, articles, null);
    }
}
