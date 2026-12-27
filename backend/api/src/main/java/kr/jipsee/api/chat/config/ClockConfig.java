package kr.jipsee.api.chat.config;

import java.time.Clock;
import kr.jipsee.global.TimeZones;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClockConfig {

    @Bean
    Clock clock() {
        return Clock.system(TimeZones.SEOUL);
    }
}
