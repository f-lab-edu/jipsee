package kr.jipsee.batch.deal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import kr.jipsee.TestcontainersConfiguration;
import kr.jipsee.batch.deal.client.RtmsRhRentClient;
import kr.jipsee.batch.deal.client.RtmsRhTradeClient;
import kr.jipsee.batch.publicdata.PublicDataApiException;
import kr.jipsee.batch.publicdata.PublicDataPage;
import kr.jipsee.deal.dto.RentDealRow;
import kr.jipsee.deal.dto.SaleDealRow;
import kr.jipsee.deal.service.CollectStatusService;
import kr.jipsee.deal.service.DealGroupRefreshService;
import kr.jipsee.region.RegionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobExecutionAlreadyRunningException;
import org.springframework.batch.core.launch.JobInstanceAlreadyCompleteException;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class DealJobIntegrationTest {

    private static final List<String> CODES = List.of("11110", "11140", "11170");

    @Autowired
    JobOperator jobOperator;

    @Autowired
    Job dailyRentCollectJob;

    @Autowired
    Job dailySaleCollectJob;

    @Autowired
    Job initialRentLoadJob;

    @Autowired
    Job initialSaleLoadJob;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @MockitoBean
    RegionService regionService;

    @MockitoBean
    RtmsRhRentClient rtmsRhRentClient;

    @MockitoBean
    RtmsRhTradeClient rtmsRhTradeClient;

    @MockitoSpyBean
    CollectStatusService collectStatusService;

    @MockitoSpyBean
    DealGroupRefreshService dealGroupRefreshService;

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
        given(rtmsRhRentClient.fetch(anyString(), any(YearMonth.class), anyInt()))
                .willAnswer(invocation -> {
                    YearMonth month = invocation.getArgument(1);
                    return new PublicDataPage<>("000", 1, List.of(rentRow(invocation.getArgument(0), month)));
                });
        given(rtmsRhTradeClient.fetch(anyString(), any(YearMonth.class), anyInt()))
                .willAnswer(invocation -> {
                    YearMonth month = invocation.getArgument(1);
                    return new PublicDataPage<>("000", 1, List.of(saleRow(invocation.getArgument(0), month)));
                });
    }

    private static RentDealRow rentRow(String sigunguCode, YearMonth month) {
        return new RentDealRow(
                sigunguCode,
                "동숭동",
                "130-69",
                null,
                2004,
                new BigDecimal("69.99"),
                4,
                month.atDay(1),
                31000,
                0,
                null,
                null,
                null,
                null,
                null);
    }

    private static SaleDealRow saleRow(String sigunguCode, YearMonth month) {
        return new SaleDealRow(
                sigunguCode, "이창동", "745-5", null, 2007, new BigDecimal("74.89"), 2, month.atDay(1), 4800, null, null);
    }

    private int count(String table) {
        return jdbcTemplate.queryForObject("select count(*) from " + table, Integer.class);
    }

    private List<String> sources() {
        return jdbcTemplate.queryForList("select source from collect_status", String.class);
    }

    private String stepStatus(String stepName) {
        return jdbcTemplate.queryForObject(
                "select status from BATCH_STEP_EXECUTION where STEP_NAME = ? order by STEP_EXECUTION_ID desc limit 1",
                String.class,
                stepName);
    }

    private int stepExecutionCount(String stepName) {
        return jdbcTemplate.queryForObject(
                "select count(*) from BATCH_STEP_EXECUTION where STEP_NAME = ?", Integer.class, stepName);
    }

    private static JobParameters collectDate(String value) {
        return new JobParametersBuilder().addString("collectDate", value).toJobParameters();
    }

    private static JobParameters endMonth(String value) {
        return new JobParametersBuilder().addString("endMonth", value).toJobParameters();
    }

    @Test
    @DisplayName("실패한 Job은 collect_status를 갱신하지 않고 같은 파라미터로 다시 시작하면 마지막으로 커밋한 키부터 이어감")
    void 실패한_Job은_collect_status를_갱신하지_않고_같은_파라미터로_다시_시작하면_마지막으로_커밋한_키부터_이어감() throws Exception {
        // given: 매매의 다섯 번째 키(11140, 2011-01)가 첫 호출에서만 실패함
        JobParameters params = endMonth("2011-02");
        given(rtmsRhTradeClient.fetch("11140", YearMonth.of(2011, 1), 1))
                .willThrow(new PublicDataApiException("테스트용 실패"))
                .willReturn(new PublicDataPage<>("000", 1, List.of(saleRow("11140", YearMonth.of(2011, 1)))));

        // when
        JobExecution failed = jobOperator.start(initialSaleLoadJob, params);

        // then
        assertThat(failed.getStatus()).isEqualTo(BatchStatus.FAILED);
        assertThat(count("sale_deal")).isEqualTo(4); // 실패한 키 앞의 4개만 커밋함
        assertThat(sources()).isEmpty();

        // when
        JobExecution resumed = jobOperator.start(initialSaleLoadJob, params);

        // then
        assertThat(resumed.getStatus()).isEqualTo(BatchStatus.COMPLETED);
        assertThat(count("sale_deal")).isEqualTo(186); // 2006-01부터 2011-02까지 62개월 x 3개 시군구
        assertThat(sources()).containsExactly("SALE_DEAL");
        then(rtmsRhTradeClient).should(times(1)).fetch("11110", YearMonth.of(2011, 2), 1);
        then(rtmsRhTradeClient).should(times(2)).fetch("11140", YearMonth.of(2011, 1), 1);
        then(rtmsRhTradeClient).should(never()).fetch(anyString(), eq(YearMonth.of(2005, 12)), anyInt());
    }

    @Test
    @DisplayName("loaded_at 갱신이 실패하면 Job은 FAILED가 되고 같은 파라미터로 다시 시작하면 수집은 건너뛰고 갱신만 다시 실행함")
    void loaded_at_갱신이_실패하면_Job은_FAILED가_되고_같은_파라미터로_다시_시작하면_수집은_건너뛰고_갱신만_다시_실행함() throws Exception {
        // given: 첫 saveLoadedAt 호출만 실패함
        JobParameters params = endMonth("2011-02");
        willThrow(new IllegalStateException("테스트용 실패"))
                .willCallRealMethod()
                .given(collectStatusService)
                .saveLoadedAt(anyString(), any(LocalDateTime.class));

        // when
        JobExecution failed = jobOperator.start(initialRentLoadJob, params);

        // then
        assertThat(failed.getStatus()).isEqualTo(BatchStatus.FAILED);
        assertThat(stepStatus("initialRentStep")).isEqualTo("COMPLETED");
        assertThat(stepStatus("rentLoadedAtStep")).isEqualTo("FAILED");
        assertThat(count("rent_deal")).isEqualTo(6);
        assertThat(sources()).isEmpty();

        // when
        JobExecution resumed = jobOperator.start(initialRentLoadJob, params);

        // then
        assertThat(resumed.getStatus()).isEqualTo(BatchStatus.COMPLETED);
        assertThat(stepExecutionCount("initialRentStep")).isEqualTo(1);
        assertThat(stepExecutionCount("rentLoadedAtStep")).isEqualTo(2);
        assertThat(count("rent_deal")).isEqualTo(6);
        assertThat(sources()).containsExactly("RENT_DEAL");
        then(rtmsRhRentClient).should(times(6)).fetch(anyString(), any(YearMonth.class), anyInt());
    }

    @Test
    @DisplayName("전월세 초기 적재 Job이 실패해도 매매 초기 적재 Job은 완료하고 collect_status는 매매만 갱신함")
    void 전월세_초기_적재_Job이_실패해도_매매_초기_적재_Job은_완료하고_collect_status는_매매만_갱신함() throws Exception {
        // given
        JobParameters params = endMonth("2011-02");
        given(rtmsRhRentClient.fetch(anyString(), any(YearMonth.class), anyInt()))
                .willThrow(new PublicDataApiException("테스트용 실패"));

        // when
        JobExecution rent = jobOperator.start(initialRentLoadJob, params);
        JobExecution sale = jobOperator.start(initialSaleLoadJob, params);

        // then
        assertThat(rent.getStatus()).isEqualTo(BatchStatus.FAILED);
        assertThat(sale.getStatus()).isEqualTo(BatchStatus.COMPLETED);
        assertThat(count("rent_deal")).isZero();
        assertThat(count("sale_deal")).isEqualTo(186);
        assertThat(sources()).containsExactly("SALE_DEAL");
    }

    @Test
    @DisplayName("STOPPED로 남은 실행은 같은 파라미터로 다시 시작하면 이어가고 STARTED로 남은 실행은 거부함")
    void STOPPED로_남은_실행은_같은_파라미터로_다시_시작하면_이어가고_STARTED로_남은_실행은_거부함() throws Exception {
        // given
        JobParameters params = endMonth("2011-02");
        given(rtmsRhTradeClient.fetch("11140", YearMonth.of(2011, 1), 1))
                .willThrow(new PublicDataApiException("테스트용 실패"))
                .willReturn(new PublicDataPage<>("000", 1, List.of(saleRow("11140", YearMonth.of(2011, 1)))));
        JobExecution failed = jobOperator.start(initialSaleLoadJob, params);

        // when: STARTED로 남은 상태를 만듦
        jdbcTemplate.update(
                "update BATCH_JOB_EXECUTION set STATUS = 'STARTED', END_TIME = null where JOB_EXECUTION_ID = ?",
                failed.getId());
        Throwable running = catchThrowable(() -> jobOperator.start(initialSaleLoadJob, params));

        // then
        assertThat(running).isInstanceOf(JobExecutionAlreadyRunningException.class);

        // when: STOPPED로 남은 상태를 만듦
        jdbcTemplate.update(
                "update BATCH_JOB_EXECUTION set STATUS = 'STOPPED', END_TIME = now() where JOB_EXECUTION_ID = ?",
                failed.getId());
        JobExecution resumed = jobOperator.start(initialSaleLoadJob, params);

        // then
        assertThat(resumed.getStatus()).isEqualTo(BatchStatus.COMPLETED);
        assertThat(count("sale_deal")).isEqualTo(186);
    }

    @Test
    @DisplayName("완료한 Job을 같은 파라미터로 다시 시작하면 거부함")
    void 완료한_Job을_같은_파라미터로_다시_시작하면_거부함() throws Exception {
        // given
        JobParameters params = endMonth("2006-02");
        JobExecution completed = jobOperator.start(initialSaleLoadJob, params);
        assertThat(completed.getStatus()).isEqualTo(BatchStatus.COMPLETED);

        // when
        Throwable thrown = catchThrowable(() -> jobOperator.start(initialSaleLoadJob, params));

        // then
        assertThat(thrown).isInstanceOf(JobInstanceAlreadyCompleteException.class);
        assertThat(count("sale_deal")).isEqualTo(6);
    }

    @Test
    @DisplayName("전월세 초기 적재는 첫 달 2011-01 앞의 달을 호출하지 않고 매매는 2006-01 앞의 달을 호출하지 않음")
    void 전월세_초기_적재는_첫_달_2011_01_앞의_달을_호출하지_않고_매매는_2006_01_앞의_달을_호출하지_않음() throws Exception {
        // given
        JobParameters params = endMonth("2011-02");

        // when
        jobOperator.start(initialRentLoadJob, params);
        jobOperator.start(initialSaleLoadJob, params);

        // then
        assertThat(count("rent_deal")).isEqualTo(6); // 2011-02, 2011-01 x 3개 시군구
        then(rtmsRhRentClient).should(never()).fetch(anyString(), eq(YearMonth.of(2010, 12)), anyInt());
        then(rtmsRhTradeClient).should(never()).fetch(anyString(), eq(YearMonth.of(2005, 12)), anyInt());
        then(rtmsRhTradeClient).should(times(1)).fetch("11110", YearMonth.of(2006, 1), 1);
    }

    @Test
    @DisplayName("일일 Job은 수집 날짜가 속한 달을 포함해 6개월을 각자의 API만 수집하고 collect_status를 갱신함")
    void 일일_Job은_수집_날짜가_속한_달을_포함해_6개월을_각자의_API만_수집하고_collect_status를_갱신함() throws Exception {
        // given
        JobParameters params = new JobParametersBuilder()
                .addString("collectDate", LocalDate.of(2026, 11, 4).toString())
                .toJobParameters();

        // when
        JobExecution rent = jobOperator.start(dailyRentCollectJob, params);

        // then
        assertThat(rent.getStatus()).isEqualTo(BatchStatus.COMPLETED);
        assertThat(count("rent_deal")).isEqualTo(18);
        assertThat(count("sale_deal")).isZero();
        assertThat(sources()).containsExactly("RENT_DEAL");

        // when
        JobExecution sale = jobOperator.start(dailySaleCollectJob, params);

        // then
        assertThat(sale.getStatus()).isEqualTo(BatchStatus.COMPLETED);
        assertThat(count("sale_deal")).isEqualTo(18);
        then(rtmsRhRentClient).should(times(1)).fetch("11170", YearMonth.of(2026, 6), 1);
        then(rtmsRhTradeClient).should(times(1)).fetch("11170", YearMonth.of(2026, 6), 1);
        then(rtmsRhRentClient).should(never()).fetch(anyString(), eq(YearMonth.of(2026, 5)), anyInt());
        assertThat(sources()).containsExactlyInAnyOrder("RENT_DEAL", "SALE_DEAL");
    }

    @Test
    @DisplayName("두 일일 Job은 수집 뒤에 deal_group을 갱신하고 초기 적재 Job은 갱신하지 않음")
    void 두_일일_Job은_수집_뒤에_deal_group을_갱신하고_초기_적재_Job은_갱신하지_않음() throws Exception {
        // given
        JobParameters daily = collectDate("2026-11-04");

        // when
        JobExecution rent = jobOperator.start(dailyRentCollectJob, daily);

        // then
        assertThat(rent.getStatus()).isEqualTo(BatchStatus.COMPLETED);
        assertThat(stepExecutionCount("dealGroupRefreshStep")).isEqualTo(1);
        assertThat(count("deal_group")).isEqualTo(3); // 전월세 3개 건물

        // when
        jobOperator.start(initialRentLoadJob, endMonth("2011-02"));
        jobOperator.start(initialSaleLoadJob, endMonth("2011-02"));

        // then
        assertThat(stepExecutionCount("dealGroupRefreshStep")).isEqualTo(1);
        assertThat(count("deal_group")).isEqualTo(3);

        // when
        JobExecution sale = jobOperator.start(dailySaleCollectJob, daily);

        // then
        assertThat(sale.getStatus()).isEqualTo(BatchStatus.COMPLETED);
        assertThat(stepExecutionCount("dealGroupRefreshStep")).isEqualTo(2);
        assertThat(count("deal_group")).isEqualTo(6); // 전월세 3개 건물과 매매 3개 건물
    }

    @Test
    @DisplayName("수집 Step이 실패하면 deal_group 갱신 Step을 실행하지 않음")
    void 수집_Step이_실패하면_deal_group_갱신_Step을_실행하지_않음() throws Exception {
        // given
        given(rtmsRhTradeClient.fetch(anyString(), any(YearMonth.class), anyInt()))
                .willThrow(new PublicDataApiException("테스트용 실패"));

        // when
        JobExecution failed = jobOperator.start(dailySaleCollectJob, collectDate("2026-11-04"));

        // then
        assertThat(failed.getStatus()).isEqualTo(BatchStatus.FAILED);
        assertThat(stepExecutionCount("dealGroupRefreshStep")).isZero();
    }

    @Test
    @DisplayName("deal_group 갱신이 실패하면 Job은 FAILED가 되고 같은 날 다시 시작하면 갱신 Step만 다시 실행함")
    void deal_group_갱신이_실패하면_Job은_FAILED가_되고_같은_날_다시_시작하면_갱신_Step만_다시_실행함() throws Exception {
        // given
        JobParameters params = collectDate("2026-11-04");
        willThrow(new IllegalStateException("테스트용 실패"))
                .willCallRealMethod()
                .given(dealGroupRefreshService)
                .refresh();

        // when
        JobExecution failed = jobOperator.start(dailySaleCollectJob, params);

        // then
        assertThat(failed.getStatus()).isEqualTo(BatchStatus.FAILED);
        assertThat(stepStatus("dealGroupRefreshStep")).isEqualTo("FAILED");

        // when
        JobExecution resumed = jobOperator.start(dailySaleCollectJob, params);

        // then
        assertThat(resumed.getStatus()).isEqualTo(BatchStatus.COMPLETED);
        assertThat(stepExecutionCount("dailySaleStep")).isEqualTo(1);
        assertThat(stepExecutionCount("saleLoadedAtStep")).isEqualTo(1);
        assertThat(stepExecutionCount("dealGroupRefreshStep")).isEqualTo(2);
        assertThat(count("deal_group")).isEqualTo(3);
    }
}
