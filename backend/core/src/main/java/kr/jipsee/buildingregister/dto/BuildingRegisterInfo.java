package kr.jipsee.buildingregister.dto;

public record BuildingRegisterInfo(
        String dongName,
        String useApprovalDate,
        Integer householdCount,
        Integer aboveGroundFloorCount,
        Integer undergroundFloorCount,
        String structureName,
        Integer passengerElevatorCount,
        Integer indoorSelfPropelledParkingCount,
        String seismicDesignApplied) {}
