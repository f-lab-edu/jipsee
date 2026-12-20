package kr.jipsee.api.chat.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("jipsee.turnstile")
public record TurnstileProperties(
        @DefaultValue("https://challenges.cloudflare.com") String baseUrl,
        @DefaultValue("") String secretKey,
        @DefaultValue("3s") Duration connectTimeout,
        @DefaultValue("5s") Duration readTimeout) {

    @Override
    public String toString() {
        return "TurnstileProperties[baseUrl=" + baseUrl + ", secretKey=***, connectTimeout=" + connectTimeout
                + ", readTimeout=" + readTimeout + "]";
    }
}
