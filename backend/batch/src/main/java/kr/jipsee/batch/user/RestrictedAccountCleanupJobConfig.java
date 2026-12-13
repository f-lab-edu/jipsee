package kr.jipsee.batch.user;

import java.time.LocalDate;
import java.time.LocalDateTime;
import kr.jipsee.user.service.UserService;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

/** 제한 계정 정리 Job 구성. 보관 기간이 지난 제한 계정 기록 삭제 */
@Configuration
public class RestrictedAccountCleanupJobConfig {

    static final String RESTRICTED_ACCOUNT_CLEANUP_JOB = "restrictedAccountCleanupJob";
    static final String PARAM_RUN_DATE = "runDate";

    private static final int RETENTION_DAYS = 60;

    /** 제한 계정 정리 Job. 식별 파라미터는 runDate */
    @Bean
    Job restrictedAccountCleanupJob(JobRepository jobRepository, Step restrictedAccountCleanupStep) {
        return new JobBuilder(RESTRICTED_ACCOUNT_CLEANUP_JOB, jobRepository)
                .start(restrictedAccountCleanupStep)
                .build();
    }

    /** 제한 계정 정리 Step */
    @Bean
    Step restrictedAccountCleanupStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            Tasklet restrictedAccountCleanupTasklet) {
        return new StepBuilder("restrictedAccountCleanupStep", jobRepository)
                .tasklet(restrictedAccountCleanupTasklet, transactionManager)
                .build();
    }

    /** 기준 시각이 실행일의 60일 전 0시인 정리 Tasklet */
    @Bean
    @StepScope
    Tasklet restrictedAccountCleanupTasklet(
            UserService userService, @Value("#{jobParameters['" + PARAM_RUN_DATE + "']}") String runDate) {
        LocalDateTime threshold =
                LocalDate.parse(runDate).minusDays(RETENTION_DAYS).atStartOfDay();
        return new RestrictedAccountCleanupTasklet(userService, threshold);
    }
}
