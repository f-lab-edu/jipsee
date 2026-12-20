package kr.jipsee.batch.buildingregister;

import static kr.jipsee.batch.buildingregister.BuildingRegisterJobConfig.JOB_NAME;
import static kr.jipsee.batch.buildingregister.BuildingRegisterJobConfig.PARAM_TARGET_MONTH;

import java.time.Clock;
import java.time.YearMonth;
import kr.jipsee.batch.common.JobParametersProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BuildingRegisterJobParametersProvider implements JobParametersProvider {
    private final Clock clock;

    @Override
    public String jobName() {
        return JOB_NAME;
    }

    @Override
    public JobParameters create() {
        return new JobParametersBuilder()
                .addString(PARAM_TARGET_MONTH, YearMonth.now(clock).toString())
                .toJobParameters();
    }
}
