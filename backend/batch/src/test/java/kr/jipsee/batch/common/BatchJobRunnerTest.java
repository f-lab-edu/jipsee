package kr.jipsee.batch.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;

import java.util.List;
import java.util.stream.Stream;
import kr.jipsee.batch.publicdata.PublicDataApiException;
import kr.jipsee.batch.publicdata.PublicDataQuotaExceededException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.JobInstance;
import org.springframework.batch.core.job.parameters.InvalidJobParametersException;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.launch.JobExecutionAlreadyRunningException;
import org.springframework.batch.core.launch.JobInstanceAlreadyCompleteException;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.launch.JobRestartException;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.boot.DefaultApplicationArguments;

/**
 * Job 실행 결과와 예외를 종료 코드(ADR 0002)로 바꾸는 규칙. 0은 성공, 1은 실패, 2는 잘못된 인자, 75는 공공데이터 한도 초과.
 * STARTED 복구와 실제 Job 실행은 BatchJobRunnerIntegrationTest에서 DB로 확인
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BatchJobRunnerTest {

    private static final String JOB_NAME = "initialSaleLoadJob";
    private static final JobParameters PARAMETERS = new JobParameters();

    @Mock
    Job job;

    @Mock
    JobParametersProvider provider;

    @Mock
    JobOperator jobOperator;

    @Mock
    JobRepository jobRepository;

    BatchJobRunner runner;

    @BeforeEach
    void setUp() {
        given(job.getName()).willReturn(JOB_NAME);
        given(provider.jobName()).willReturn(JOB_NAME);
        given(provider.create()).willReturn(PARAMETERS);
        runner = new BatchJobRunner(JOB_NAME, List.of(job), List.of(provider), jobOperator, jobRepository);
    }

    private static JobExecution execution(BatchStatus status, Throwable... failures) {
        JobExecution execution = new JobExecution(1L, new JobInstance(1L, JOB_NAME), PARAMETERS);
        execution.setStatus(status);
        for (Throwable failure : failures) {
            execution.addFailureException(failure);
        }
        return execution;
    }

    @Nested
    @DisplayName("실행 전 검사")
    class BeforeStart {

        @Test
        @DisplayName("이름이 같은 Job이 없으면 종료 코드 2")
        void 이름이_같은_Job이_없으면_종료_코드_2() {
            // given
            BatchJobRunner noJob =
                    new BatchJobRunner(JOB_NAME, List.of(), List.of(provider), jobOperator, jobRepository);

            // when
            noJob.run(new DefaultApplicationArguments());

            // then
            assertThat(noJob.getExitCode()).isEqualTo(2);
        }

        @Test
        @DisplayName("파라미터 제공자가 없는 Job이면 종료 코드 2")
        void 파라미터_제공자가_없는_Job이면_종료_코드_2() {
            // given
            BatchJobRunner noProvider =
                    new BatchJobRunner(JOB_NAME, List.of(job), List.of(), jobOperator, jobRepository);

            // when
            noProvider.run(new DefaultApplicationArguments());

            // then
            assertThat(noProvider.getExitCode()).isEqualTo(2);
        }

        @Test
        @DisplayName("파라미터 제공자가 IllegalArgumentException을 던지면 종료 코드 2")
        void 파라미터_제공자가_IllegalArgumentException을_던지면_종료_코드_2() {
            // given
            given(provider.create()).willThrow(new IllegalArgumentException("잘못된 값"));

            // when
            runner.run(new DefaultApplicationArguments());

            // then
            assertThat(runner.getExitCode()).isEqualTo(2);
        }
    }

    static Stream<Arguments> results() {
        return Stream.of(
                Arguments.of(execution(BatchStatus.COMPLETED), 0),
                Arguments.of(execution(BatchStatus.STOPPED), 1),
                Arguments.of(execution(BatchStatus.FAILED, new PublicDataApiException("응답 이상")), 1),
                Arguments.of(execution(BatchStatus.FAILED, new PublicDataQuotaExceededException("호출 한도 초과(22)")), 75),
                Arguments.of(
                        execution(
                                BatchStatus.FAILED,
                                new IllegalStateException("감싼 예외", new PublicDataQuotaExceededException("22"))),
                        75),
                Arguments.of(execution(BatchStatus.ABANDONED), 1));
    }

    @ParameterizedTest(name = "{0}, 종료 코드 {1}")
    @MethodSource("results")
    @DisplayName("Job 실행 결과를 종료 코드로 바꿈")
    void Job_실행_결과를_종료_코드로_바꿈(JobExecution execution, int code) throws Exception {
        // given
        given(jobOperator.start(job, PARAMETERS)).willReturn(execution);

        // when
        runner.run(new DefaultApplicationArguments());

        // then
        assertThat(runner.getExitCode()).isEqualTo(code);
    }

    static Stream<Arguments> startFailures() {
        return Stream.of(
                Arguments.of(new JobInstanceAlreadyCompleteException("이미 완료됨"), 0),
                Arguments.of(new JobExecutionAlreadyRunningException("이미 실행 중임"), 1),
                Arguments.of(new InvalidJobParametersException("잘못된 파라미터"), 2),
                Arguments.of(new JobRestartException("재시작할 수 없음"), 1),
                Arguments.of(new IllegalStateException("예상하지 못한 오류"), 1));
    }

    @ParameterizedTest(name = "{0}, 종료 코드 {1}")
    @MethodSource("startFailures")
    @DisplayName("Job을 시작할 때 예외가 나면 종류에 맞는 종료 코드로 끝냄")
    void Job을_시작할_때_예외가_나면_종류에_맞는_종료_코드로_끝냄(Exception exception, int code) throws Exception {
        // given
        willThrow(exception).given(jobOperator).start(job, PARAMETERS);

        // when
        runner.run(new DefaultApplicationArguments());

        // then
        assertThat(runner.getExitCode()).isEqualTo(code);
    }
}
