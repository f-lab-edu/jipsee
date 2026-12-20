package kr.jipsee.batch.law;

import static kr.jipsee.batch.law.LawJobConfig.DAILY_LAW_JOB;

import java.time.Clock;
import kr.jipsee.batch.common.JobParametersProvider;
import kr.jipsee.batch.deal.DailyCollectJobParametersProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class LawJobParametersConfig {

    @Bean
    JobParametersProvider dailyLawJobParametersProvider(Clock clock) {
        return new DailyCollectJobParametersProvider(DAILY_LAW_JOB, clock);
    }
}
