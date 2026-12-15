package kr.jipsee.batch.user;

import static kr.jipsee.batch.user.RestrictedAccountCleanupJobConfig.PARAM_RUN_DATE;
import static kr.jipsee.batch.user.RestrictedAccountCleanupJobConfig.RESTRICTED_ACCOUNT_CLEANUP_JOB;

import java.time.Clock;
import java.time.LocalDate;
import kr.jipsee.batch.common.JobParametersProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;

/** 제한 계정 정리 Job의 파라미터 계산. runDate는 실행일(KST) */
@RequiredArgsConstructor
public class RestrictedAccountCleanupJobParametersProvider implements JobParametersProvider {

    private final Clock clock;

    @Override
    public String jobName() {
        return RESTRICTED_ACCOUNT_CLEANUP_JOB;
    }

    @Override
    public JobParameters create() {
        return new JobParametersBuilder()
                .addString(PARAM_RUN_DATE, LocalDate.now(clock).toString())
                .toJobParameters();
    }
}
