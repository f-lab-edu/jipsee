package kr.jipsee.buildingregister.repository;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import kr.jipsee.buildingregister.entity.BuildingRegister;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class BuildingRegisterBulkRepository {
    private static final int BATCH_SIZE = 1000;
    private static final String INSERT = """
            insert into building_register (management_register_key, building_id, sigungu_code, legal_dong_code,
                plat_gb_cd, bun, ji, name, dong_name, etc_purpose, structure_name, use_approval_date,
                household_count, above_ground_floor_count, underground_floor_count, passenger_elevator_count,
                indoor_self_propelled_parking_count, total_floor_area, seismic_design_applied)
            values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private final JdbcTemplate jdbcTemplate;

    public void deleteByLegalDong(String sigunguCode, String legalDongCode) {
        jdbcTemplate.update(
                "delete from building_register where sigungu_code = ? and legal_dong_code = ?",
                sigunguCode,
                legalDongCode);
    }

    public void insertAll(List<BuildingRegister> registers) {
        jdbcTemplate.batchUpdate(INSERT, registers, BATCH_SIZE, (statement, register) -> {
            statement.setString(1, register.getManagementRegisterKey());
            statement.setString(2, register.getBuildingId());
            statement.setString(3, register.getSigunguCode());
            statement.setString(4, register.getLegalDongCode());
            statement.setString(5, register.getPlatGbCd());
            statement.setString(6, register.getBun());
            statement.setString(7, register.getJi());
            statement.setString(8, register.getName());
            statement.setString(9, register.getDongName());
            statement.setString(10, register.getEtcPurpose());
            statement.setString(11, register.getStructureName());
            statement.setString(12, register.getUseApprovalDate());
            statement.setObject(13, register.getHouseholdCount());
            statement.setObject(14, register.getAboveGroundFloorCount());
            statement.setObject(15, register.getUndergroundFloorCount());
            statement.setObject(16, register.getPassengerElevatorCount());
            statement.setObject(17, register.getIndoorSelfPropelledParkingCount());
            statement.setBigDecimal(18, register.getTotalFloorArea());
            statement.setString(19, register.getSeismicDesignApplied());
        });
    }

    public Set<String> findDealGroupBuildingIds(String sigunguCode, String legalDongName) {
        return new HashSet<>(jdbcTemplate.queryForList(
                "select concat(sigungu_code, '-', legal_dong_name, '-', lot_number) from deal_group"
                        + " where sigungu_code = ? and legal_dong_name = ?",
                String.class,
                sigunguCode,
                legalDongName));
    }
}
