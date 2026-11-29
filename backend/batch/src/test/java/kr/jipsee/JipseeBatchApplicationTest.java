package kr.jipsee;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import kr.jipsee.batch.common.BatchJobRunner;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.ExitCodeGenerator;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.jdbc.core.JdbcTemplate;

class JipseeBatchApplicationTest {

    private static AnnotationConfigApplicationContext context(boolean withJobProperty, int generatedExitCode) {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        if (withJobProperty) {
            context.getEnvironment()
                    .getPropertySources()
                    .addFirst(new MapPropertySource("test", Map.of(BatchJobRunner.RUN_JOB_PROPERTY, "someJob")));
        }
        context.registerBean(ExitCodeGenerator.class, () -> () -> generatedExitCode);
        context.refresh();
        return context;
    }

    /** 배치 앱을 실제 MySQL(Testcontainers)에 시작함. Job 이름 프로퍼티는 주어진 경우에만 지정 */
    private static ConfigurableApplicationContext start(String... properties) {
        return new SpringApplicationBuilder(JipseeBatchApplication.class, TestcontainersConfiguration.class)
                .profiles("test")
                .properties(properties)
                .run();
    }

    private static int executions(ConfigurableApplicationContext context) {
        return context.getBean(JdbcTemplate.class)
                .queryForObject("select count(*) from BATCH_JOB_EXECUTION", Integer.class);
    }

    @Nested
    @DisplayName("종료 코드 결정")
    class ExitCode {

        @Test
        @DisplayName("Job 이름 프로퍼티가 없으면 2를 반환하고 컨텍스트를 종료함")
        void Job_이름_프로퍼티가_없으면_2를_반환하고_컨텍스트를_종료함() {
            // given
            AnnotationConfigApplicationContext context = context(false, 0);

            // when
            int exitCode = JipseeBatchApplication.exitCode(context);

            // then
            assertThat(exitCode).isEqualTo(2);
            assertThat(context.isActive()).isFalse();
        }

        @Test
        @DisplayName("Job 이름 프로퍼티가 있으면 ExitCodeGenerator의 값을 반환함")
        void Job_이름_프로퍼티가_있으면_ExitCodeGenerator의_값을_반환함() {
            // given
            AnnotationConfigApplicationContext context = context(true, 75);

            // when
            int exitCode = JipseeBatchApplication.exitCode(context);

            // then
            assertThat(exitCode).isEqualTo(75);
            assertThat(context.isActive()).isFalse();
        }
    }

    @Nested
    @DisplayName("앱 시작")
    class Start {

        @Test
        @DisplayName("jipsee.batch.run.job이 없으면 Job을 실행하지 않고 종료 코드 2로 끝남")
        void jipsee_batch_run_job이_없으면_Job을_실행하지_않고_종료_코드_2로_끝남() {
            // given
            ConfigurableApplicationContext context = start();
            int executions = executions(context);

            // when
            int exitCode = JipseeBatchApplication.exitCode(context);

            // then
            assertThat(executions).isZero();
            assertThat(exitCode).isEqualTo(2);
        }

        @Test
        @DisplayName("jipsee.batch.run.job이 없는 Job 이름이면 Job을 실행하지 않고 종료 코드 2로 끝남")
        void jipsee_batch_run_job이_없는_Job_이름이면_Job을_실행하지_않고_종료_코드_2로_끝남() {
            // given
            ConfigurableApplicationContext context = start(BatchJobRunner.RUN_JOB_PROPERTY + "=noSuchJob");
            int executions = executions(context);

            // when
            int exitCode = JipseeBatchApplication.exitCode(context);

            // then
            assertThat(executions).isZero();
            assertThat(exitCode).isEqualTo(2);
        }

        @Test
        @DisplayName("jipsee.batch.run.job이 false여도 값과 상관없이 없는 Job 이름으로 보아 종료 코드 2로 끝남")
        void jipsee_batch_run_job이_false여도_값과_상관없이_없는_Job_이름으로_보아_종료_코드_2로_끝남() {
            // given
            ConfigurableApplicationContext context = start(BatchJobRunner.RUN_JOB_PROPERTY + "=false");
            int executions = executions(context);

            // when
            int exitCode = JipseeBatchApplication.exitCode(context);

            // then
            assertThat(executions).isZero();
            assertThat(exitCode).isEqualTo(2);
        }
    }
}
