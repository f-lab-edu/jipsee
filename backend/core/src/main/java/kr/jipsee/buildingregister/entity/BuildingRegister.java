package kr.jipsee.buildingregister.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import kr.jipsee.buildingregister.dto.BuildingRegisterRow;
import kr.jipsee.global.BaseEntity;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "building_register")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BuildingRegister extends BaseEntity {

    @Id
    @Column(length = 22)
    private String managementRegisterKey;

    @Column(nullable = false, length = 80)
    private String buildingId;

    @Column(nullable = false, columnDefinition = "char(5)")
    private String sigunguCode;

    @Column(nullable = false, columnDefinition = "char(5)")
    private String legalDongCode;

    @Column(nullable = false, columnDefinition = "char(1)")
    private String platGbCd;

    @Column(nullable = false, columnDefinition = "char(4)")
    private String bun;

    @Column(nullable = false, columnDefinition = "char(4)")
    private String ji;

    @Column(length = 200)
    private String name;

    @Column(length = 100)
    private String dongName;

    @Column(length = 100)
    private String etcPurpose;

    @Column(length = 50)
    private String structureName;

    @Column(columnDefinition = "char(8)")
    private String useApprovalDate;

    private Integer householdCount;

    private Integer aboveGroundFloorCount;

    private Integer undergroundFloorCount;

    private Integer passengerElevatorCount;

    private Integer indoorSelfPropelledParkingCount;

    @Column(precision = 14, scale = 4)
    private BigDecimal totalFloorArea;

    @Column(columnDefinition = "char(1)")
    private String seismicDesignApplied;

    private BuildingRegister(BuildingRegisterRow row, String buildingId) {
        this.managementRegisterKey = row.managementRegisterKey();
        this.buildingId = buildingId;
        this.sigunguCode = row.sigunguCd();
        this.legalDongCode = row.bjdongCd();
        this.platGbCd = row.platGbCd();
        this.bun = row.bun();
        this.ji = row.ji();
        this.name = row.name();
        this.dongName = row.dongName();
        this.etcPurpose = row.etcPurpose();
        this.structureName = row.structureName();
        this.useApprovalDate = row.useApprovalDate();
        this.householdCount = row.householdCount();
        this.aboveGroundFloorCount = row.aboveGroundFloorCount();
        this.undergroundFloorCount = row.undergroundFloorCount();
        this.passengerElevatorCount = row.passengerElevatorCount();
        this.indoorSelfPropelledParkingCount = row.indoorSelfPropelledParkingCount();
        this.totalFloorArea = row.totalFloorArea();
        this.seismicDesignApplied = row.seismicDesignApplied();
    }

    public static BuildingRegister create(BuildingRegisterRow row, String buildingId) {
        return new BuildingRegister(row, buildingId);
    }
}
