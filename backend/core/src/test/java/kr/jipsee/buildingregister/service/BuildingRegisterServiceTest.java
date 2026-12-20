package kr.jipsee.buildingregister.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import kr.jipsee.TestcontainersConfiguration;
import kr.jipsee.buildingregister.dto.BuildingRegisterInfo;
import kr.jipsee.buildingregister.dto.BuildingRegisterReplaceResult;
import kr.jipsee.buildingregister.dto.BuildingRegisterRow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class BuildingRegisterServiceTest {
    private static final String SIGUNGU_CODE = "11140";
    private static final String BJDONG_CODE = "17300";

    @Autowired
    BuildingRegisterService buildingRegisterService;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("delete from building_register");
        jdbcTemplate.update("delete from deal_group");
        insertDealGroup("12-3");
    }

    private void insertDealGroup(String lotNumber) {
        jdbcTemplate.update(
                "insert into deal_group (sigungu_code, legal_dong_name, lot_number, last_deal_date)"
                        + " values ('11140', '만리동1가', ?, '2026-11-01')",
                lotNumber);
    }

    private void insertRegister(String key, String bjdongCode) {
        jdbcTemplate.update(
                "insert into building_register (management_register_key, building_id, sigungu_code, legal_dong_code,"
                        + " plat_gb_cd, bun, ji) values (?, '11140-만리동1가-12-3', '11140', ?, '0', '0012', '0003')",
                key,
                bjdongCode);
    }

    @Test
    @DisplayName("건물 id로 동별 표제부 항목을 조회하고 없는 id는 빈 목록임")
    void 건물_id로_동별_표제부_항목을_조회하고_없는_id는_빈_목록임() {
        buildingRegisterService.replaceByDong(SIGUNGU_CODE, BJDONG_CODE, List.of(row("K1", "0012", "0003")));

        assertThat(buildingRegisterService.findByBuildingId("11140-만리동1가-12-3"))
                .containsExactly(new BuildingRegisterInfo("101동", "20150101", 12, 5, 1, "철근콘크리트구조", 1, 8, "1"));
        assertThat(buildingRegisterService.findByBuildingId("11140-만리동1가-99")).isEmpty();
    }

    private BuildingRegisterRow row(String key, String bun, String ji) {
        return new BuildingRegisterRow(
                key,
                SIGUNGU_CODE,
                BJDONG_CODE,
                "0",
                bun,
                ji,
                "초원빌라",
                "101동",
                null,
                "철근콘크리트구조",
                "20150101",
                12,
                5,
                1,
                1,
                8,
                null,
                "1");
    }

    private List<String> storedKeys() {
        return jdbcTemplate.queryForList(
                "select management_register_key from building_register order by management_register_key", String.class);
    }

    @Test
    @DisplayName("건물 id가 deal_group에 있는 행만 저장하고 그 법정동의 기존 행을 삭제하며 다른 법정동의 행은 유지함")
    void 건물_id가_deal_group에_있는_행만_저장하고_그_법정동의_기존_행을_삭제하며_다른_법정동의_행은_유지함() {
        insertRegister("OLD-1", BJDONG_CODE);
        insertRegister("OTHER-1", "17400");

        BuildingRegisterReplaceResult result = buildingRegisterService.replaceByDong(
                SIGUNGU_CODE, BJDONG_CODE, List.of(row("NEW-IN", "0012", "0003"), row("NEW-OUT", "0099", "0000")));

        assertThat(storedKeys()).containsExactly("NEW-IN", "OTHER-1");
        assertThat(result).isEqualTo(new BuildingRegisterReplaceResult(1, 1));
    }

    @Test
    @DisplayName("값이 없는 정수와 연면적 컬럼은 null로 저장함")
    void 값이_없는_정수와_연면적_컬럼은_null로_저장함() {
        BuildingRegisterRow rowWithoutValues = new BuildingRegisterRow(
                "NULLS",
                SIGUNGU_CODE,
                BJDONG_CODE,
                "0",
                "0012",
                "0003",
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null);

        buildingRegisterService.replaceByDong(SIGUNGU_CODE, BJDONG_CODE, List.of(rowWithoutValues));

        assertThat(jdbcTemplate.queryForObject(
                        "select count(*) from building_register where management_register_key = 'NULLS'"
                                + " and household_count is null and above_ground_floor_count is null"
                                + " and underground_floor_count is null and passenger_elevator_count is null"
                                + " and indoor_self_propelled_parking_count is null and total_floor_area is null",
                        Integer.class))
                .isEqualTo(1);
    }

    @Test
    @DisplayName("삽입 중 실패하면 기존 행이 유지됨")
    void 삽입_중_실패하면_기존_행이_유지됨() {
        insertRegister("OLD-1", BJDONG_CODE);

        assertThatThrownBy(() -> buildingRegisterService.replaceByDong(
                        SIGUNGU_CODE,
                        BJDONG_CODE,
                        List.of(row("DUPLICATED", "0012", "0003"), row("DUPLICATED", "0012", "0003"))))
                .isInstanceOf(RuntimeException.class);

        assertThat(storedKeys()).containsExactly("OLD-1");
    }
}
