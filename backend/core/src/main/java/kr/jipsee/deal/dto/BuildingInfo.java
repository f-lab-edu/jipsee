package kr.jipsee.deal.dto;

import java.util.List;
import kr.jipsee.buildingregister.dto.BuildingRegisterInfo;

/** 건물 상세 조회 결과 */
public record BuildingInfo(
        BuildingKey key, String name, String address, List<GroupDeal> deals, List<BuildingRegisterInfo> register) {

    public String displayName() {
        return name != null ? name : address;
    }
}
