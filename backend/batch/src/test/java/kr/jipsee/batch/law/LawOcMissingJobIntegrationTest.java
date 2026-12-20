package kr.jipsee.batch.law;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import java.util.List;
import kr.jipsee.TestcontainersConfiguration;
import kr.jipsee.batch.deal.client.FakeRtmsApi;
import kr.jipsee.region.RegionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(properties = "jipsee.law.api.oc=")
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, FakeRtmsApi.Config.class})
class LawOcMissingJobIntegrationTest {

    @Autowired
    JobOperator jobOperator;

    @Autowired
    Job dailyRentCollectJob;

    @Autowired
    Job dailyLawCollectJob;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @MockitoBean
    RegionService regionService;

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
        jdbcTemplate.update("delete from rent_deal");
        jdbcTemplate.update("delete from deal_group");
        jdbcTemplate.update("delete from collect_status");
        given(regionService.sigunguCodes()).willReturn(List.of("11110"));
    }

    private static JobParameters collectDate() {
        return new JobParametersBuilder().addString("collectDate", "2026-12-21").toJobParameters();
    }

    @Test
    @DisplayName("LAW_OC가 없어도 월세 수집 Job은 정상 시작하고 법령 수집 Job은 LAW_OC 미설정 메시지로 실패함")
    void LAW_OC가_없어도_월세_수집_Job은_정상_시작하고_법령_수집_Job은_LAW_OC_미설정_메시지로_실패함() throws Exception {
        JobExecution rent = jobOperator.start(dailyRentCollectJob, collectDate());
        JobExecution law = jobOperator.start(dailyLawCollectJob, collectDate());

        assertThat(rent.getStatus().name()).isEqualTo("COMPLETED");
        assertThat(law.getStatus().name()).isEqualTo("FAILED");
        assertThat(law.getAllFailureExceptions())
                .anySatisfy(e -> assertThat(e).rootCause().hasMessageContaining("LAW_OC"));
        assertThat(jdbcTemplate.queryForObject(
                        "select count(*) from collect_status where source = 'LAW'", Integer.class))
                .isZero();
    }
}
