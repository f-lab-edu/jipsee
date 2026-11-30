package kr.jipsee.batch.deal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.BDDMockito.given;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiFunction;
import java.util.stream.Stream;
import kr.jipsee.TestcontainersConfiguration;
import kr.jipsee.batch.deal.client.FakeRtmsApi;
import kr.jipsee.batch.deal.client.FakeRtmsApi.Call;
import kr.jipsee.batch.deal.client.FakeRtmsApi.Kind;
import kr.jipsee.deal.dto.RentDealRow;
import kr.jipsee.deal.dto.SaleDealRow;
import kr.jipsee.deal.service.RentDealService;
import kr.jipsee.deal.service.SaleDealService;
import kr.jipsee.region.RegionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.ThrowingSupplier;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobInstanceAlreadyCompleteException;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.client.ResponseCreator;

@SpringBootTest
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, FakeRtmsApi.Config.class})
class DealJobIntegrationTest {

    private static final List<String> CODES = List.of("11110", "11140", "11170");
    private static final String FIRST_CODE = "11110";
    private static final YearMonth NOVEMBER = YearMonth.of(2026, 11);
    private static final int DEFAULT_AMOUNT = 1000;
    private static final int SEEDED_AMOUNT = 777;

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

    @Autowired
    FakeRtmsApi api;

    @Autowired
    RentDealService rentDealService;

    @Autowired
    SaleDealService saleDealService;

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

    private static String table(Kind kind) {
        return kind == Kind.RENT ? "rent_deal" : "sale_deal";
    }

    private static String amountColumn(Kind kind) {
        return kind == Kind.RENT ? "deposit" : "deal_amount";
    }

    private Job dailyJob(Kind kind) {
        return kind == Kind.RENT ? dailyRentCollectJob : dailySaleCollectJob;
    }

    private int count(String table) {
        return jdbcTemplate.queryForObject("select count(*) from " + table, Integer.class);
    }

    private List<String> sources() {
        return jdbcTemplate.queryForList("select source from collect_status", String.class);
    }

    private List<Long> ids(String table) {
        return jdbcTemplate.queryForList("select id from " + table + " order by id", Long.class);
    }

    private List<String> dealMonths(String table) {
        return jdbcTemplate.queryForList(
                "select distinct date_format(deal_date, '%Y-%m') from " + table + " order by 1", String.class);
    }

    /** 첫 키(시군구 11110, 2026-11)의 거래 행. id와 금액 */
    private List<Map<String, Object>> firstKeyRows(Kind kind) {
        return jdbcTemplate.queryForList(
                "select id, " + amountColumn(kind) + " as amount from " + table(kind)
                        + " where sigungu_code = ? and deal_date between '2026-11-01' and '2026-11-30' order by id",
                FIRST_CODE);
    }

    private List<Integer> amounts(String table, String column) {
        return jdbcTemplate.queryForList("select distinct " + column + " from " + table, Integer.class);
    }

    private String status(JobExecution execution) {
        return jdbcTemplate.queryForObject(
                "select status from BATCH_JOB_EXECUTION where JOB_EXECUTION_ID = ?", String.class, execution.getId());
    }

    private void seed(Kind kind, String sigunguCode, YearMonth month, int amount, int rows) {
        if (kind == Kind.RENT) {
            List<RentDealRow> list = new ArrayList<>();
            for (int i = 0; i < rows; i++) {
                list.add(new RentDealRow(
                        sigunguCode,
                        "동숭동",
                        "130-69",
                        null,
                        2004,
                        new BigDecimal("69.99"),
                        4,
                        month.atDay(1),
                        amount,
                        0,
                        null,
                        null,
                        null,
                        null,
                        null));
            }
            rentDealService.replace(sigunguCode, month, list);
            return;
        }

        List<SaleDealRow> list = new ArrayList<>();
        for (int i = 0; i < rows; i++) {
            list.add(new SaleDealRow(
                    sigunguCode,
                    "이창동",
                    "745-5",
                    null,
                    2007,
                    new BigDecimal("74.89"),
                    2,
                    month.atDay(1),
                    amount,
                    null,
                    null));
        }
        saleDealService.replace(sigunguCode, month, list);
    }

    /** 테이블 이름을 잠시 바꿔 DB 쪽 오류를 만든 채로 action을 실행하고 이름을 되돌림 */
    private <T> T withTableMissing(String table, ThrowingSupplier<T> action) throws Throwable {
        jdbcTemplate.execute("rename table " + table + " to " + table + "_off");
        try {
            return action.get();
        } finally {
            jdbcTemplate.execute("rename table " + table + "_off to " + table);
        }
    }

    private static JobParameters collectDate(String value) {
        return new JobParametersBuilder().addString("collectDate", value).toJobParameters();
    }

    private static JobParameters endMonth(String value) {
        return new JobParametersBuilder().addString("endMonth", value).toJobParameters();
    }

    private static boolean isFirstKey(Call call) {
        return FIRST_CODE.equals(call.sigunguCode()) && NOVEMBER.equals(call.dealMonth());
    }

    @Test
    @DisplayName("실패한 Job은 collect_status를 갱신하지 않고 같은 파라미터로 다시 시작하면 마지막으로 커밋한 키부터 이어감")
    void 실패한_Job은_collect_status를_갱신하지_않고_같은_파라미터로_다시_시작하면_마지막으로_커밋한_키부터_이어감() throws Exception {
        // given: 매매의 다섯 번째 키(11140, 2011-01)가 처음에만 4xx로 실패함
        JobParameters params = endMonth("2011-02");
        AtomicBoolean failing = new AtomicBoolean(true);
        api.respond(call -> failing.get()
                        && "11140".equals(call.sigunguCode())
                        && YearMonth.of(2011, 1).equals(call.dealMonth())
                ? FakeRtmsApi.badRequest()
                : null);

        // when
        JobExecution failed = jobOperator.start(initialSaleLoadJob, params);
        List<Long> committedIds = ids("sale_deal");
        failing.set(false);

        // then
        assertThat(status(failed)).isEqualTo("FAILED");
        assertThat(committedIds).hasSize(4); // 실패한 키 앞의 4개만 커밋함
        assertThat(sources()).isEmpty();

        // when
        JobExecution resumed = jobOperator.start(initialSaleLoadJob, params);

        // then
        assertThat(status(resumed)).isEqualTo("COMPLETED");
        assertThat(count("sale_deal")).isEqualTo(186); // 2006-01부터 2011-02까지 62개월 x 3개 시군구
        assertThat(ids("sale_deal")).containsAll(committedIds); // 커밋한 키를 다시 수집하지 않아 id가 그대로임
        assertThat(sources()).containsExactly("SALE_DEAL");
    }

    @Test
    @DisplayName("collect_status 저장이 실패하면 Job은 FAILED가 되고 같은 파라미터로 다시 시작하면 수집은 다시 하지 않고 저장만 이어감")
    void collect_status_저장이_실패하면_Job은_FAILED가_되고_같은_파라미터로_다시_시작하면_수집은_다시_하지_않고_저장만_이어감() throws Throwable {
        // given
        JobParameters params = endMonth("2011-02");

        // when: collect_status 테이블이 없는 상태로 실행
        JobExecution failed = withTableMissing("collect_status", () -> jobOperator.start(initialRentLoadJob, params));
        List<Long> collectedIds = ids("rent_deal");

        // then
        assertThat(status(failed)).isEqualTo("FAILED");
        assertThat(collectedIds).hasSize(6);
        assertThat(sources()).isEmpty();

        // when
        JobExecution resumed = jobOperator.start(initialRentLoadJob, params);

        // then
        assertThat(status(resumed)).isEqualTo("COMPLETED");
        assertThat(ids("rent_deal")).isEqualTo(collectedIds); // 수집을 다시 하지 않아 id가 그대로임
        assertThat(sources()).containsExactly("RENT_DEAL");
    }

    @Test
    @DisplayName("전월세 초기 적재 Job이 실패해도 매매 초기 적재 Job은 완료하고 collect_status는 매매만 갱신함")
    void 전월세_초기_적재_Job이_실패해도_매매_초기_적재_Job은_완료하고_collect_status는_매매만_갱신함() throws Exception {
        // given
        JobParameters params = endMonth("2011-02");
        api.respond(call -> call.kind() == Kind.RENT ? FakeRtmsApi.badRequest() : null);

        // when
        JobExecution rent = jobOperator.start(initialRentLoadJob, params);
        JobExecution sale = jobOperator.start(initialSaleLoadJob, params);

        // then
        assertThat(status(rent)).isEqualTo("FAILED");
        assertThat(status(sale)).isEqualTo("COMPLETED");
        assertThat(count("rent_deal")).isZero();
        assertThat(count("sale_deal")).isEqualTo(186);
        assertThat(sources()).containsExactly("SALE_DEAL");
    }

    @Test
    @DisplayName("완료한 Job을 같은 파라미터로 다시 시작하면 거부함")
    void 완료한_Job을_같은_파라미터로_다시_시작하면_거부함() throws Exception {
        // given
        JobParameters params = endMonth("2006-02");
        JobExecution completed = jobOperator.start(initialSaleLoadJob, params);
        assertThat(status(completed)).isEqualTo("COMPLETED");

        // when
        Throwable thrown = catchThrowable(() -> jobOperator.start(initialSaleLoadJob, params));

        // then
        assertThat(thrown).isInstanceOf(JobInstanceAlreadyCompleteException.class);
        assertThat(count("sale_deal")).isEqualTo(6);
    }

    @Test
    @DisplayName("초기 적재 Job은 각자의 거래 테이블만 채우고 collect_status를 갱신함")
    void 초기_적재_Job은_각자의_거래_테이블만_채우고_collect_status를_갱신함() throws Exception {
        // given
        JobParameters params = endMonth("2011-02");

        // when
        JobExecution rent = jobOperator.start(initialRentLoadJob, params);

        // then
        assertThat(status(rent)).isEqualTo("COMPLETED");
        assertThat(count("rent_deal")).isEqualTo(6); // 2011-02, 2011-01 x 3개 시군구
        assertThat(count("sale_deal")).isZero();
        assertThat(sources()).containsExactly("RENT_DEAL");

        // when
        JobExecution sale = jobOperator.start(initialSaleLoadJob, params);

        // then
        assertThat(status(sale)).isEqualTo("COMPLETED");
        assertThat(count("sale_deal")).isEqualTo(186);
        assertThat(sources()).containsExactlyInAnyOrder("RENT_DEAL", "SALE_DEAL");
    }

    @Test
    @DisplayName("일일 Job은 수집 날짜가 속한 달을 포함해 6개월을 각자의 API만 수집하고 collect_status를 현재 시각(KST)으로 갱신함")
    void 일일_Job은_수집_날짜가_속한_달을_포함해_6개월을_각자의_API만_수집하고_collect_status를_현재_시각_KST로_갱신함() throws Exception {
        // given
        JobParameters params = collectDate("2026-11-04");
        LocalDateTime before = LocalDateTime.now(ZoneId.of("Asia/Seoul")).truncatedTo(ChronoUnit.SECONDS);

        // when
        JobExecution rent = jobOperator.start(dailyRentCollectJob, params);
        LocalDateTime after = LocalDateTime.now(ZoneId.of("Asia/Seoul")).plusSeconds(1);

        // then
        assertThat(status(rent)).isEqualTo("COMPLETED");
        assertThat(count("rent_deal")).isEqualTo(18);
        assertThat(dealMonths("rent_deal"))
                .containsExactly("2026-06", "2026-07", "2026-08", "2026-09", "2026-10", "2026-11");
        assertThat(count("sale_deal")).isZero();
        assertThat(sources()).containsExactly("RENT_DEAL");
        LocalDateTime loadedAt = jdbcTemplate.queryForObject(
                "select loaded_at from collect_status where source = 'RENT_DEAL'", LocalDateTime.class);
        assertThat(loadedAt).isBetween(before, after);

        // when
        JobExecution sale = jobOperator.start(dailySaleCollectJob, params);

        // then
        assertThat(status(sale)).isEqualTo("COMPLETED");
        assertThat(count("sale_deal")).isEqualTo(18);
        assertThat(sources()).containsExactlyInAnyOrder("RENT_DEAL", "SALE_DEAL");
    }

    @Test
    @DisplayName("재수집하면 시군구와 계약 월의 기존 행은 새 응답 행으로 바뀌고 수집 범위 밖의 행은 그대로임")
    void 재수집하면_시군구와_계약_월의_기존_행은_새_응답_행으로_바뀌고_수집_범위_밖의_행은_그대로임() throws Exception {
        // given
        seed(Kind.RENT, FIRST_CODE, NOVEMBER, SEEDED_AMOUNT, 2);
        seed(Kind.RENT, FIRST_CODE, YearMonth.of(2025, 1), SEEDED_AMOUNT, 1);

        // when
        JobExecution rent = jobOperator.start(dailyRentCollectJob, collectDate("2026-11-04"));

        // then
        assertThat(status(rent)).isEqualTo("COMPLETED");
        assertThat(firstKeyRows(Kind.RENT))
                .hasSize(1)
                .allSatisfy(row -> assertThat(row).containsEntry("amount", DEFAULT_AMOUNT));
        assertThat(jdbcTemplate.queryForList(
                        "select deposit from rent_deal where deal_date = '2025-01-01'", Integer.class))
                .containsExactly(SEEDED_AMOUNT);
        assertThat(count("rent_deal")).isEqualTo(18 + 1);
    }

    @Test
    @DisplayName("두 일일 Job은 수집 뒤에 deal_group을 갱신하고 초기 적재 Job은 갱신하지 않음")
    void 두_일일_Job은_수집_뒤에_deal_group을_갱신하고_초기_적재_Job은_갱신하지_않음() throws Exception {
        // given
        JobParameters daily = collectDate("2026-11-04");

        // when
        JobExecution rent = jobOperator.start(dailyRentCollectJob, daily);

        // then
        assertThat(status(rent)).isEqualTo("COMPLETED");
        assertThat(count("deal_group")).isEqualTo(3); // 전월세 3개 건물

        // when
        jobOperator.start(initialRentLoadJob, endMonth("2011-02"));
        jobOperator.start(initialSaleLoadJob, endMonth("2011-02"));

        // then
        assertThat(count("deal_group")).isEqualTo(3);

        // when
        JobExecution sale = jobOperator.start(dailySaleCollectJob, daily);

        // then
        assertThat(status(sale)).isEqualTo("COMPLETED");
        assertThat(count("deal_group")).isEqualTo(6); // 전월세 3개 건물과 매매 3개 건물
    }

    @Test
    @DisplayName("수집이 한도 초과로 실패하면 deal_group을 갱신하지 않아 전날 상태를 유지함")
    void 수집이_한도_초과로_실패하면_deal_group을_갱신하지_않아_전날_상태를_유지함() throws Exception {
        // given
        jdbcTemplate.update("insert into deal_group (sigungu_code, legal_dong_name, lot_number, name, last_deal_date)"
                + " values ('99999', '전날동', '1', '전날 건물', '2026-11-03')");
        api.respond(call -> FakeRtmsApi.quotaExceeded());

        // when
        JobExecution failed = jobOperator.start(dailySaleCollectJob, collectDate("2026-11-04"));

        // then
        assertThat(status(failed)).isEqualTo("FAILED");
        assertThat(jdbcTemplate.queryForList("select name from deal_group", String.class))
                .containsExactly("전날 건물");
    }

    @Test
    @DisplayName("deal_group 갱신이 실패하면 Job은 FAILED가 되고 같은 날 다시 시작하면 수집은 다시 하지 않고 갱신만 이어감")
    void deal_group_갱신이_실패하면_Job은_FAILED가_되고_같은_날_다시_시작하면_수집은_다시_하지_않고_갱신만_이어감() throws Throwable {
        // given
        JobParameters params = collectDate("2026-11-04");

        // when: deal_group 테이블이 없는 상태로 실행
        JobExecution failed = withTableMissing("deal_group", () -> jobOperator.start(dailySaleCollectJob, params));
        List<Long> collectedIds = ids("sale_deal");

        // then
        assertThat(status(failed)).isEqualTo("FAILED");
        assertThat(collectedIds).hasSize(18);

        // when
        JobExecution resumed = jobOperator.start(dailySaleCollectJob, params);

        // then
        assertThat(status(resumed)).isEqualTo("COMPLETED");
        assertThat(ids("sale_deal")).isEqualTo(collectedIds); // 수집을 다시 하지 않아 id가 그대로임
        assertThat(count("deal_group")).isEqualTo(3);
    }

    static Stream<Arguments> incompleteResponses() {
        List<Arguments> arguments = new ArrayList<>();
        for (Kind kind : Kind.values()) {
            arguments.add(Arguments.of(kind, "받은 건수가 totalCount보다 적음", (BiFunction<FakeRtmsApi, Call, ResponseCreator>)
                    (fake, call) -> call.pageNo() == 1 ? fake.page(call, 3, 2) : fake.page(call, 3, 0)));
            arguments.add(Arguments.of(kind, "받은 건수가 totalCount보다 많음", (BiFunction<FakeRtmsApi, Call, ResponseCreator>)
                    (fake, call) -> fake.page(call, 1, 2)));
            arguments.add(Arguments.of(kind, "resultCode가 000이 아님", (BiFunction<FakeRtmsApi, Call, ResponseCreator>)
                    (fake, call) -> fake.page(call, "99", 1, 1)));
            arguments.add(Arguments.of(kind, "HTTP 4xx 오류", (BiFunction<FakeRtmsApi, Call, ResponseCreator>)
                    (fake, call) -> FakeRtmsApi.badRequest()));
        }
        return arguments.stream();
    }

    @ParameterizedTest(name = "{0}, {1}")
    @MethodSource("incompleteResponses")
    @DisplayName("응답이 불완전하면 Job은 FAILED가 되고 그 시군구와 계약 월의 기존 행은 지우지 않음")
    void 응답이_불완전하면_Job은_FAILED가_되고_그_시군구와_계약_월의_기존_행은_지우지_않음(
            Kind kind, String ignored, BiFunction<FakeRtmsApi, Call, ResponseCreator> response) throws Exception {
        // given: 첫 키에 기존 행 2건이 있고 그 키의 응답만 불완전함
        seed(kind, FIRST_CODE, NOVEMBER, SEEDED_AMOUNT, 2);
        List<Map<String, Object>> existing = firstKeyRows(kind);
        api.respond(call -> isFirstKey(call) && call.kind() == kind ? response.apply(api, call) : null);

        // when
        JobExecution failed = jobOperator.start(dailyJob(kind), collectDate("2026-11-04"));

        // then
        assertThat(status(failed)).isEqualTo("FAILED");
        assertThat(firstKeyRows(kind)).isEqualTo(existing);
        assertThat(amounts(table(kind), amountColumn(kind))).containsExactly(SEEDED_AMOUNT);
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    @DisplayName("기존 행이 있는데 0건이 오면 API 오류로 보고 교체하지 않고 나머지 키는 계속 수집함")
    void 기존_행이_있는데_0건이_오면_API_오류로_보고_교체하지_않고_나머지_키는_계속_수집함(Kind kind) throws Exception {
        // given
        seed(kind, FIRST_CODE, NOVEMBER, SEEDED_AMOUNT, 2);
        List<Map<String, Object>> existing = firstKeyRows(kind);
        api.respond(call -> isFirstKey(call) && call.kind() == kind ? api.page(call, 0, 0) : null);

        // when
        JobExecution job = jobOperator.start(dailyJob(kind), collectDate("2026-11-04"));

        // then
        assertThat(status(job)).isEqualTo("COMPLETED");
        assertThat(firstKeyRows(kind)).isEqualTo(existing);
        assertThat(count(table(kind))).isEqualTo(17 + 2); // 나머지 17개 키는 1건씩 수집
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    @DisplayName("기존 행이 없으면 0건이 와도 정상이라 행을 만들지 않고 나머지 키는 수집함")
    void 기존_행이_없으면_0건이_와도_정상이라_행을_만들지_않고_나머지_키는_수집함(Kind kind) throws Exception {
        // given
        api.respond(call -> isFirstKey(call) && call.kind() == kind ? api.page(call, 0, 0) : null);

        // when
        JobExecution job = jobOperator.start(dailyJob(kind), collectDate("2026-11-04"));

        // then
        assertThat(status(job)).isEqualTo("COMPLETED");
        assertThat(firstKeyRows(kind)).isEmpty();
        assertThat(count(table(kind))).isEqualTo(17);
    }

    @Test
    @DisplayName("한도 초과로 실패한 다음 날 일일 수집은 최근 6개월을 처음 키부터 모두 다시 수집함")
    void 한도_초과로_실패한_다음_날_일일_수집은_최근_6개월을_처음_키부터_모두_다시_수집함() throws Exception {
        // given: 첫날은 여섯 번째 키(11170, 2026-10)에서 오류 22가 발생함
        api.respond(call ->
                "11170".equals(call.sigunguCode()) && YearMonth.of(2026, 10).equals(call.dealMonth())
                        ? FakeRtmsApi.quotaExceeded()
                        : null);

        // when
        JobExecution firstDay = jobOperator.start(dailySaleCollectJob, collectDate("2026-11-04"));

        // then
        assertThat(status(firstDay)).isEqualTo("FAILED");
        assertThat(count("sale_deal")).isEqualTo(5);
        assertThat(amounts("sale_deal", "deal_amount")).containsExactly(DEFAULT_AMOUNT);

        // given: 다음 날은 한도가 풀리고 거래 금액이 바뀜
        api.reset();
        api.amount(2000);

        // when
        JobExecution nextDay = jobOperator.start(dailySaleCollectJob, collectDate("2026-11-05"));

        // then: 첫날 커밋한 키까지 포함해 18개 키가 모두 다음 날 응답으로 바뀜
        assertThat(status(nextDay)).isEqualTo("COMPLETED");
        assertThat(count("sale_deal")).isEqualTo(18);
        assertThat(amounts("sale_deal", "deal_amount")).containsExactly(2000);
    }
}
