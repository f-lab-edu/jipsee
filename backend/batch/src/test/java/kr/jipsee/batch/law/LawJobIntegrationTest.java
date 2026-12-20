package kr.jipsee.batch.law;

import static kr.jipsee.batch.law.client.FakeLawApi.article;
import static kr.jipsee.batch.law.client.FakeLawApi.body;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import kr.jipsee.TestcontainersConfiguration;
import kr.jipsee.batch.law.client.FakeLawApi;
import kr.jipsee.law.dto.LawArticleRow;
import kr.jipsee.law.dto.LawDocument;
import kr.jipsee.law.service.LawService;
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

@SpringBootTest
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, FakeLawApi.Config.class})
class LawJobIntegrationTest {
    private static final List<String> LAW_IDS = List.of("001248", "004950", "014450", "001706");
    private static final LocalDateTime OLD = LocalDateTime.of(2020, 1, 1, 4, 0);

    @Autowired
    JobOperator jobOperator;

    @Autowired
    Job dailyLawCollectJob;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Autowired
    FakeLawApi api;

    @Autowired
    LawService lawService;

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
        jdbcTemplate.update("delete from law_article");
        jdbcTemplate.update("delete from law");
        jdbcTemplate.update("delete from collect_status");
        api.reset();
    }

    private JobExecution run(String collectDate) throws Exception {
        JobParameters parameters =
                new JobParametersBuilder().addString("collectDate", collectDate).toJobParameters();

        return jobOperator.start(dailyLawCollectJob, parameters);
    }

    private String status(JobExecution execution) {
        return jdbcTemplate.queryForObject(
                "select status from BATCH_JOB_EXECUTION where JOB_EXECUTION_ID = ?", String.class, execution.getId());
    }

    private int articleCount(String lawId) {
        return jdbcTemplate.queryForObject("select count(*) from law_article where law_id = ?", Integer.class, lawId);
    }

    private String content(String lawId, int articleNumber, int branchNumber) {
        return jdbcTemplate.queryForObject(
                "select content from law_article where law_id = ? and article_number = ? and branch_number = ?",
                String.class,
                lawId,
                articleNumber,
                branchNumber);
    }

    private LocalDateTime loadedAt() {
        return jdbcTemplate.queryForObject(
                "select loaded_at from collect_status where source = 'LAW'", LocalDateTime.class);
    }

    @Test
    @DisplayName("law 행이 없으면 법령 4종의 law 행이 생성되고 조문 행만 law_article에 저장됨")
    void law_행이_없으면_법령_4종의_law_행이_생성되고_조문_행만_law_article에_저장됨() throws Exception {
        JobExecution execution = run("2026-12-21");

        assertThat(status(execution)).isEqualTo("COMPLETED");
        assertThat(jdbcTemplate.queryForList("select id from law order by id", String.class))
                .containsExactly("001248", "001706", "004950", "014450");
        assertThat(articleCount("001248")).isEqualTo(3);
        assertThat(articleCount("004950")).isEqualTo(3);
        assertThat(articleCount("014450")).isEqualTo(3);
        assertThat(jdbcTemplate.queryForObject(
                        "select count(*) from law_article where law_id = '001248' and content like '제1장%'",
                        Integer.class))
                .isZero();
    }

    @Test
    @DisplayName("민법은 제618조부터 제654조 37개만 저장하고 제651조는 삭제 조문 원문 그대로 제목이 빈 값임")
    void 민법은_제618조부터_제654조_37개만_저장하고_제651조는_삭제_조문_원문_그대로_제목이_빈_값임() throws Exception {
        run("2026-12-21");

        assertThat(jdbcTemplate.queryForObject(
                        "select min(article_number) from law_article where law_id = '001706'", Integer.class))
                .isEqualTo(618);
        assertThat(jdbcTemplate.queryForObject(
                        "select max(article_number) from law_article where law_id = '001706'", Integer.class))
                .isEqualTo(654);
        assertThat(articleCount("001706")).isEqualTo(37);
        assertThat(content("001706", 651, 0)).isEqualTo("제651조 삭제 <2016.1.6>");
        assertThat(jdbcTemplate.queryForObject(
                        "select title from law_article where law_id = '001706' and article_number = 651", String.class))
                .isEmpty();
    }

    @Test
    @DisplayName("저장된 law_key와 effective_date가 응답과 같으면 다음 날 실행해도 조문은 바뀌지 않고 LAW 기준 시각만 갱신됨")
    void 저장된_law_key와_effective_date가_응답과_같으면_다음_날_실행해도_조문은_바뀌지_않고_LAW_기준_시각만_갱신됨() throws Exception {
        run("2026-12-21");
        jdbcTemplate.update("update law_article set content = '직접 바꾼 값' where law_id = '001248'");
        jdbcTemplate.update("update collect_status set loaded_at = ? where source = 'LAW'", OLD);

        JobExecution execution = run("2026-12-22");

        assertThat(status(execution)).isEqualTo("COMPLETED");
        assertThat(content("001248", 1, 0)).isEqualTo("직접 바꾼 값");
        assertThat(loadedAt()).isAfter(OLD);
    }

    @Test
    @DisplayName("한 법령의 law_key가 저장값과 다르면 그 법령의 조문 전체만 교체되고 교체 중 실패하면 기존 조문이 유지됨")
    void 한_법령의_law_key가_저장값과_다르면_그_법령의_조문_전체만_교체되고_교체_중_실패하면_기존_조문이_유지됨() throws Exception {
        run("2026-12-21");
        jdbcTemplate.update("update law_article set content = '직접 바꾼 값'");
        api.respond(call -> "001248".equals(call.lawId())
                ? FakeLawApi.xml(
                        body("001248", "00124820260101" + "99999", article(7, 0, "조문", "새 조문", "제7조 새 본문", "")))
                : null);

        JobExecution execution = run("2026-12-22");

        assertThat(status(execution)).isEqualTo("COMPLETED");
        assertThat(articleCount("001248")).isEqualTo(1);
        assertThat(content("001248", 7, 0)).isEqualTo("제7조 새 본문");
        assertThat(content("004950", 1, 0)).isEqualTo("직접 바꾼 값");
        assertThat(content("001706", 618, 0)).isEqualTo("직접 바꾼 값");

        Throwable thrown = catchThrowable(() -> lawService.replace(
                new LawDocument(
                        "004950",
                        "시행령",
                        "00495020260101" + "11111",
                        LocalDate.of(2026, 1, 1),
                        List.of(new LawArticleRow(1, 0, null, "제1조 변경 시도"))),
                LocalDateTime.now()));

        assertThat(thrown).isNotNull();
        assertThat(content("004950", 1, 0)).isEqualTo("직접 바꾼 값");
    }

    @Test
    @DisplayName("응답의 조문이 0건이면 기존 조문이 유지되고 Job이 실패함")
    void 응답의_조문이_0건이면_기존_조문이_유지되고_Job이_실패함() throws Exception {
        run("2026-12-21");
        api.respond(call -> "001248".equals(call.lawId())
                ? FakeLawApi.xml(body("001248", FakeLawApi.lawKey("001248"), article(1, 0, "전문", "", "제1장", "")))
                : null);
        jdbcTemplate.update("update law set law_key = 'changed' where id = '001248'");

        JobExecution execution = run("2026-12-22");

        assertThat(status(execution)).isEqualTo("FAILED");
        assertThat(articleCount("001248")).isEqualTo(3);
    }
}
