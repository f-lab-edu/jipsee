package kr.jipsee.batch.buildingregister;

import java.time.Clock;
import kr.jipsee.batch.common.JobParametersProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BuildingRegisterJobParametersConfig {

    @Bean
    JobParametersProvider buildingRegisterJobParametersProvider(Clock clock) {
        return new BuildingRegisterJobParametersProvider(clock);
    }
}
