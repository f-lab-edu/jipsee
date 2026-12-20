package kr.jipsee.batch.law;

import java.time.Duration;
import kr.jipsee.batch.law.client.LawApiClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(LawProperties.class)
public class LawConfig {

    @Bean
    @Qualifier("lawRestClient")
    RestClient lawRestClient(LawProperties properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(properties.api().connectTimeout());
        factory.setReadTimeout(properties.api().readTimeout());

        return RestClient.builder()
                .requestFactory(factory)
                .baseUrl(properties.api().baseUrl())
                .build();
    }

    @Bean
    @Qualifier("lawRetryTemplate")
    RetryTemplate lawRetryTemplate() {
        return LawApiClient.retryTemplate(Duration.ofSeconds(2));
    }
}
