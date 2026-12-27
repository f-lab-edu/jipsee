package kr.jipsee.api.chat.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("jipsee.chat")
public record ChatProperties(
        @DefaultValue("anthropic/claude-haiku-5.5") String model, Boolean enabled) {

    public ChatProperties {
        enabled = Boolean.TRUE.equals(enabled);
    }
}
