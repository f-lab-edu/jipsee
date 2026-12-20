package kr.jipsee.buildingregister.service;

import kr.jipsee.region.RegionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BuildingIdConverter {
    private static final String LAND = "0";
    private static final String MOUNTAIN = "1";

    private final RegionService regionService;

    public String toBuildingId(String sigunguCd, String bjdongCd, String platGbCd, String bun, String ji) {
        if (!LAND.equals(platGbCd) && !MOUNTAIN.equals(platGbCd)) {
            return null;
        }

        return regionService
                .legalDongName(sigunguCd, bjdongCd)
                .map(legalDongName -> sigunguCd + "-" + legalDongName + "-" + lotNumber(platGbCd, bun, ji))
                .orElse(null);
    }

    private static String lotNumber(String platGbCd, String bun, String ji) {
        String main = String.valueOf(Integer.parseInt(bun));
        int sub = Integer.parseInt(ji);
        String lot = sub == 0 ? main : main + "-" + sub;

        return MOUNTAIN.equals(platGbCd) ? "산" + lot : lot;
    }
}
