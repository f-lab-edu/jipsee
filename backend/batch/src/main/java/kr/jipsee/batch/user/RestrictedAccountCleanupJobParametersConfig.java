package kr.jipsee.batch.user;

import java.time.Clock;
import kr.jipsee.batch.common.JobParametersProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 제한 계정 정리 Job의 파라미터 제공자 빈 구성 */
@Configuration
public class RestrictedAccountCleanupJobParametersConfig {

    /** 제한 계정 정리 Job의 파라미터 제공자 */
    @Bean
    JobParametersProvider restrictedAccountCleanupJobParametersProvider(Clock clock) {
        return new RestrictedAccountCleanupJobParametersProvider(clock);
    }
}
