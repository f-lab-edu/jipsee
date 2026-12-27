package kr.jipsee.api.chat.config;

import java.util.List;
import java.util.Map;
import kr.jipsee.api.chat.service.ChatLimitAdvisor;
import kr.jipsee.api.chat.service.UsageRecordingAdvisor;
import org.springframework.ai.chat.client.ChatClientBuilderCustomizer;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(ChatProperties.class)
public class ChatLlmConfig {

    private static final int MAX_TOKENS = 2048;
    private static final Map<String, Object> PROVIDER = Map.of("order", List.of("anthropic"), "allow_fallbacks", false);
    private static final Map<String, Object> CACHE_CONTROL = Map.of("type", "ephemeral");

    @Bean
    ChatClientBuilderCustomizer chatClientOptionsCustomizer(ChatProperties properties) {
        return builder -> builder.defaultOptions(options(properties));
    }

    @Bean
    ChatClientBuilderCustomizer usageRecordingCustomizer() {
        return builder -> builder.defaultAdvisors(new ChatLimitAdvisor(), new UsageRecordingAdvisor());
    }

    public static OpenAiChatOptions.Builder options(ChatProperties properties) {
        return OpenAiChatOptions.builder()
                .model(properties.model())
                .maxTokens(MAX_TOKENS)
                .extraBody(Map.of("provider", PROVIDER, "cache_control", CACHE_CONTROL));
    }
}
