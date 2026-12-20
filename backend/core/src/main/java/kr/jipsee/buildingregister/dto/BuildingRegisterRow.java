package kr.jipsee.buildingregister.dto;

import java.math.BigDecimal;

public record BuildingRegisterRow(
        String managementRegisterKey,
        String sigunguCd,
        String bjdongCd,
        String platGbCd,
        String bun,
        String ji,
        String name,
        String dongName,
        String etcPurpose,
        String structureName,
        String useApprovalDate,
        Integer householdCount,
        Integer aboveGroundFloorCount,
        Integer undergroundFloorCount,
        Integer passengerElevatorCount,
        Integer indoorSelfPropelledParkingCount,
        BigDecimal totalFloorArea,
        String seismicDesignApplied) {}
