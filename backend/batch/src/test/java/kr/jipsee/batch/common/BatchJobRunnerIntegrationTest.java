package kr.jipsee.batch.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import java.time.YearMonth;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import kr.jipsee.TestcontainersConfiguration;
import kr.jipsee.batch.deal.client.FakeRtmsApi;
import kr.jipsee.region.RegionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.client.ResponseCreator;

@SpringBootTest(properties = "jipsee.batch.deal.initial-load-end-month=2011-02")
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, FakeRtmsApi.Config.class})
class BatchJobRunnerIntegrationTest {

    private static final String SALE_JOB = "initialSaleLoadJob";
    private static final List<String> CODES = List.of("11110", "11140", "11170");

    @Autowired
    Collection<Job> jobs;

    @Autowired
    Collection<JobParametersProvider> providers;

    @Autowired
    JobOperator jobOperator;

    @Autowired
    JobRepository jobRepository;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Autowired
    FakeRtmsApi api;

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
        jdbcTemplate.update("delete from sale_deal");
        jdbcTemplate.update("delete from collect_status");
        jdbcTemplate.update("delete from deal_group");
        given(regionService.sigunguCodes()).willReturn(CODES);
        api.reset();
    }

    private int run(String jobName) {
        BatchJobRunner runner = new BatchJobRunner(jobName, jobs, providers, jobOperator, jobRepository);
        runner.run(new DefaultApplicationArguments());
        return runner.getExitCode();
    }

    private int count(String table) {
        return jdbcTemplate.queryForObject("select count(*) from " + table, Integer.class);
    }

    private List<Long> saleIds() {
        return jdbcTemplate.queryForList("select id from sale_deal order by id", Long.class);
    }

    private List<String> executionStatuses(String jobName) {
        return jdbcTemplate.queryForList(
                "select e.STATUS from BATCH_JOB_EXECUTION e join BATCH_JOB_INSTANCE i"
                        + " on e.JOB_INSTANCE_ID = i.JOB_INSTANCE_ID where i.JOB_NAME = ? order by e.JOB_EXECUTION_ID",
                String.class,
                jobName);
    }

    /** 매매 키(11140, 2011-01)의 응답만 failing이 true인 동안 지정한 응답으로 바꿈. 앞의 키 4개는 커밋됨 */
    private AtomicBoolean failSaleKeyWhileTrue(ResponseCreator response) {
        AtomicBoolean failing = new AtomicBoolean(true);
        api.respond(call -> failing.get()
                        && "11140".equals(call.sigunguCode())
                        && YearMonth.of(2011, 1).equals(call.dealMonth())
                ? response
                : null);
        return failing;
    }

    /** 첫 실행이 실패한 뒤 실행 기록을 STARTED로 되돌려 프로세스가 끊긴 상태를 만들고 실행 ID를 반환 */
    private long startAndLeaveStarted() throws Exception {
        JobParameters parameters =
                new JobParametersBuilder().addString("endMonth", "2011-02").toJobParameters();
        Job job = jobs.stream()
                .filter(j -> SALE_JOB.equals(j.getName()))
                .findFirst()
                .orElseThrow();
        long id = jobOperator.start(job, parameters).getId();
        jdbcTemplate.update(
                "update BATCH_JOB_EXECUTION set STATUS = 'STARTED', END_TIME = null where JOB_EXECUTION_ID = ?", id);
        jdbcTemplate.update(
                "update BATCH_STEP_EXECUTION set STATUS = 'STARTED', END_TIME = null"
                        + " where JOB_EXECUTION_ID = ? and STATUS = 'FAILED'",
                id);
        return id;
    }

    @ParameterizedTest
    @ValueSource(strings = {"dailyRentCollectJob", "dailySaleCollectJob", "initialRentLoadJob", "initialSaleLoadJob"})
    @DisplayName("Jenkins가 실행하는 Job 4개는 모두 종료 코드 0으로 끝나고 실행 기록이 COMPLETED임")
    void Jenkins가_실행하는_Job_4개는_모두_종료_코드_0으로_끝나고_실행_기록이_COMPLETED임(String jobName) {
        // when
        int exitCode = run(jobName);

        // then
        assertThat(exitCode).isZero();
        assertThat(executionStatuses(jobName)).containsExactly("COMPLETED");
    }

    @Test
    @DisplayName("Job을 끝까지 실행하면 종료 코드 0이고 거래를 모두 수집함")
    void Job을_끝까지_실행하면_종료_코드_0이고_거래를_모두_수집함() {
        // when
        int exitCode = run(SALE_JOB);

        // then
        assertThat(exitCode).isZero();
        assertThat(count("sale_deal")).isEqualTo(186);
    }

    @Test
    @DisplayName("이미 완료한 Job을 다시 실행하면 종료 코드 0이고 새 실행 기록을 만들지 않음")
    void 이미_완료한_Job을_다시_실행하면_종료_코드_0이고_새_실행_기록을_만들지_않음() {
        // given
        run(SALE_JOB);

        // when
        int exitCode = run(SALE_JOB);

        // then
        assertThat(exitCode).isZero();
        assertThat(executionStatuses(SALE_JOB)).containsExactly("COMPLETED");
    }

    @Test
    @DisplayName("한도 초과(22)로 실패하면 종료 코드 75이고 다시 실행하면 이어서 완료해 종료 코드 0")
    void 한도_초과_22로_실패하면_종료_코드_75이고_다시_실행하면_이어서_완료해_종료_코드_0() {
        // given
        AtomicBoolean failing = failSaleKeyWhileTrue(FakeRtmsApi.quotaExceeded());

        // when
        int first = run(SALE_JOB);
        List<Long> committedIds = saleIds();
        failing.set(false);

        // then
        assertThat(first).isEqualTo(75);
        assertThat(committedIds).hasSize(4);

        // when
        int second = run(SALE_JOB);

        // then
        assertThat(second).isZero();
        assertThat(count("sale_deal")).isEqualTo(186);
        assertThat(saleIds()).containsAll(committedIds);
    }

    @Test
    @DisplayName("한도 초과가 아닌 오류로 실패하면 종료 코드 1")
    void 한도_초과가_아닌_오류로_실패하면_종료_코드_1() {
        // given
        failSaleKeyWhileTrue(FakeRtmsApi.badRequest());

        // when
        int exitCode = run(SALE_JOB);

        // then
        assertThat(exitCode).isEqualTo(1);
        assertThat(executionStatuses(SALE_JOB)).containsExactly("FAILED");
    }

    @Test
    @DisplayName("STARTED로 남은 실행은 FAILED로 복구하고 마지막 커밋 위치부터 이어서 완료함")
    void STARTED로_남은_실행은_FAILED로_복구하고_마지막_커밋_위치부터_이어서_완료함() throws Exception {
        // given
        AtomicBoolean failing = failSaleKeyWhileTrue(FakeRtmsApi.badRequest());
        long staleId = startAndLeaveStarted();
        List<Long> committedIds = saleIds();
        failing.set(false);

        // when
        int exitCode = run(SALE_JOB);

        // then
        assertThat(exitCode).isZero();
        assertThat(executionStatuses(SALE_JOB)).containsExactly("FAILED", "COMPLETED");
        assertThat(jdbcTemplate.queryForObject(
                        "select status from BATCH_JOB_EXECUTION where JOB_EXECUTION_ID = ?", String.class, staleId))
                .isEqualTo("FAILED");
        assertThat(count("sale_deal")).isEqualTo(186);
        assertThat(committedIds).hasSize(4);
        assertThat(saleIds()).containsAll(committedIds);
    }
}
