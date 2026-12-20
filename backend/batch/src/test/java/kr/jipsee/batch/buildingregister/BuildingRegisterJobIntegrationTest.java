package kr.jipsee.batch.buildingregister;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import kr.jipsee.TestcontainersConfiguration;
import kr.jipsee.batch.buildingregister.client.FakeBuildingRegisterApi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
@ExtendWith(OutputCaptureExtension.class)
@Import({TestcontainersConfiguration.class, FakeBuildingRegisterApi.Config.class})
class BuildingRegisterJobIntegrationTest {

    private static final String SIGUNGU = "11140";
    private static final JobParameters TARGET_MONTH =
            new JobParametersBuilder().addString("targetMonth", "2026-12").toJobParameters();

    @Autowired
    JobOperator jobOperator;

    @Autowired
    Job monthlyBuildingRegisterJob;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Autowired
    FakeBuildingRegisterApi api;

    @BeforeEach
    void setUp() {
        for (String table : List.of(
                "BATCH_STEP_EXECUTION_CONTEXT",
                "BATCH_STEP_EXECUTION",
                "BATCH_JOB_EXECUTION_CONTEXT",
                "BATCH_JOB_EXECUTION_PARAMS",
                "BATCH_JOB_EXECUTION",
                "BATCH_JOB_INSTANCE")) {
            jdbcTemplate.update("delete from " + table);
        }
        jdbcTemplate.update("delete from building_register");
        jdbcTemplate.update("delete from collect_status");
        jdbcTemplate.update("delete from deal_group");
        api.reset();
    }

    private void insertDealGroup(String legalDongName, String lotNumber) {
        jdbcTemplate.update(
                "insert into deal_group (sigungu_code, legal_dong_name, lot_number, last_deal_date)"
                        + " values (?, ?, ?, '2026-11-01')",
                SIGUNGU,
                legalDongName,
                lotNumber);
    }

    private List<String> buildingIds() {
        return jdbcTemplate.queryForList(
                "select building_id from building_register order by building_id", String.class);
    }

    private List<String> collectedDongs() {
        return api.requests().stream()
                .map(uri -> uri.getRawQuery().replaceAll(".*bjdongCd=(\\d+).*", "$1"))
                .toList();
    }

    @Test
    @DisplayName("deal_group에 있는 건물 id의 표제부만 저장하고 collect_status를 갱신하며 요약 로그에 건너뛴 법정동 수와 버려진 행 수를 남김")
    void deal_group에_있는_건물_id의_표제부만_저장하고_collect_status를_갱신하며_요약_로그에_건너뛴_법정동_수와_버려진_행_수를_남김(CapturedOutput output)
            throws Exception {
        insertDealGroup("만리동1가", "12-3");
        insertDealGroup("만리동1가", "13-3");
        insertDealGroup("만리동2가", "12-3");
        insertDealGroup("사전에없는동", "1");
        api.respond(call -> api.page(call, 3, 3));

        JobExecution execution = jobOperator.start(monthlyBuildingRegisterJob, TARGET_MONTH);

        assertThat(execution.getStatus().name()).isEqualTo("COMPLETED");
        assertThat(buildingIds()).containsExactly("11140-만리동1가-12-3", "11140-만리동1가-13-3", "11140-만리동2가-12-3");
        assertThat(collectedDongs()).containsExactly("17300", "17400");
        assertThat(jdbcTemplate.queryForList("select source from collect_status", String.class))
                .containsExactly("BUILDING_REGISTER");
        assertThat(output.getOut()).contains("건너뛴 법정동 1곳").contains("시군구 11140, 법정동 17300, 1행");
    }

    @Test
    @DisplayName("호출 한도에 도달하면 완료된 법정동은 유지하고 같은 targetMonth로 다시 실행하면 남은 법정동부터 이어서 수집함")
    void 호출_한도에_도달하면_완료된_법정동은_유지하고_같은_targetMonth로_다시_실행하면_남은_법정동부터_이어서_수집함() throws Exception {
        insertDealGroup("만리동1가", "12-3");
        insertDealGroup("만리동2가", "12-3");
        api.respond(call -> "17400".equals(call.bjdongCd()) ? FakeBuildingRegisterApi.quotaExceeded() : null);

        JobExecution failed = jobOperator.start(monthlyBuildingRegisterJob, TARGET_MONTH);

        assertThat(failed.getStatus().name()).isEqualTo("FAILED");
        assertThat(buildingIds()).containsExactly("11140-만리동1가-12-3");
        assertThat(jdbcTemplate.queryForList("select source from collect_status", String.class))
                .isEmpty();

        api.reset();
        JobExecution resumed = jobOperator.start(monthlyBuildingRegisterJob, TARGET_MONTH);

        assertThat(resumed.getStatus().name()).isEqualTo("COMPLETED");
        assertThat(buildingIds()).containsExactly("11140-만리동1가-12-3", "11140-만리동2가-12-3");
        assertThat(collectedDongs()).containsExactly("17400");
    }

    @Test
    @DisplayName("한도 도달 뒤 재실행 사이에 법정동 목록이 바뀌어도 마지막 완료 키보다 큰 법정동을 건너뛰지 않고 수집함")
    void 한도_도달_뒤_재실행_사이에_법정동_목록이_바뀌어도_마지막_완료_키보다_큰_법정동을_건너뛰지_않고_수집함() throws Exception {
        insertDealGroup("충정로1가", "12-3");
        insertDealGroup("중림동", "12-3");
        insertDealGroup("만리동1가", "12-3");
        api.respond(call -> "17300".equals(call.bjdongCd()) ? FakeBuildingRegisterApi.quotaExceeded() : null);

        JobExecution failed = jobOperator.start(monthlyBuildingRegisterJob, TARGET_MONTH);

        assertThat(failed.getStatus().name()).isEqualTo("FAILED");
        assertThat(buildingIds()).containsExactly("11140-중림동-12-3", "11140-충정로1가-12-3");

        jdbcTemplate.update("delete from deal_group where legal_dong_name = '충정로1가'");
        insertDealGroup("의주로2가", "12-3");
        insertDealGroup("만리동2가", "12-3");
        api.reset();
        JobExecution resumed = jobOperator.start(monthlyBuildingRegisterJob, TARGET_MONTH);

        assertThat(resumed.getStatus().name()).isEqualTo("COMPLETED");
        assertThat(collectedDongs()).containsExactly("17200", "17300", "17400");
    }
}
