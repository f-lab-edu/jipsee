package kr.jipsee.api.deal.dto;

import java.util.List;
import kr.jipsee.buildingregister.dto.BuildingRegisterInfo;

public record BuildingRegisterResponse(List<Dong> dongs) {

    public static BuildingRegisterResponse from(List<BuildingRegisterInfo> infos) {
        return new BuildingRegisterResponse(infos.stream().map(Dong::from).toList());
    }

    public record Dong(
            String dongName,
            String useApprovalDate,
            Integer householdCount,
            Integer aboveGroundFloorCount,
            Integer undergroundFloorCount,
            String structureName,
            Integer passengerElevatorCount,
            Integer indoorSelfPropelledParkingCount,
            String seismicDesignApplied) {

        static Dong from(BuildingRegisterInfo info) {
            return new Dong(
                    info.dongName(),
                    info.useApprovalDate(),
                    info.householdCount(),
                    info.aboveGroundFloorCount(),
                    info.undergroundFloorCount(),
                    info.structureName(),
                    info.passengerElevatorCount(),
                    info.indoorSelfPropelledParkingCount(),
                    info.seismicDesignApplied());
        }
    }
}
