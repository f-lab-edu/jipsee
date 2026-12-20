package kr.jipsee.deal.dto;

import java.util.List;

/** 수집 출처 이름 상수. collect_status.source 값 */
public final class CollectSource {
    public static final String RENT_DEAL = "RENT_DEAL";
    public static final String SALE_DEAL = "SALE_DEAL";
    public static final String LAW = "LAW";
    public static final String BUILDING_REGISTER = "BUILDING_REGISTER";

    public static final List<String> DISPLAYED = List.of(RENT_DEAL, SALE_DEAL, LAW, BUILDING_REGISTER);

    private CollectSource() {}
}
