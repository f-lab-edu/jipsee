package kr.jipsee.api.chat.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import kr.jipsee.api.chat.service.TopicClassifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.model.chat.client.autoconfigure.ChatClientAutoConfiguration;
import org.springframework.ai.model.openai.autoconfigure.OpenAiChatAutoConfiguration;
import org.springframework.ai.model.tool.autoconfigure.ToolCallingAutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

class ChatLlmConfigTest {

    private static final String COMPLETION = """
            {"id":"x","object":"chat.completion","created":1,"model":"m","choices":[{"index":0,"finish_reason":"stop","message":{"role":"assistant","content":"답"}}],"usage":{"prompt_tokens":1,"completion_tokens":1,"total_tokens":2}}
            """;

    private HttpServer server;
    private final AtomicReference<String> requestBody = new AtomicReference<>();
    private volatile String answer = "답";

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] response = COMPLETION
                    .replace("\"content\":\"답\"", "\"content\":\"" + answer + "\"")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private ApplicationContextRunner runner() {
        return new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(
                        ToolCallingAutoConfiguration.class,
                        OpenAiChatAutoConfiguration.class,
                        ChatClientAutoConfiguration.class))
                .withUserConfiguration(ChatLlmConfig.class)
                .withPropertyValues(
                        "spring.ai.openai.api-key=test-key",
                        "spring.ai.openai.base-url=http://127.0.0.1:"
                                + server.getAddress().getPort());
    }

    private JsonNode send(String... properties) throws Exception {
        runner().withPropertyValues(properties).run(context -> {
            ChatClient client = context.getBean(ChatClient.Builder.class).build();
            client.prompt().user("질문").call().content();
        });
        return new ObjectMapper().readTree(requestBody.get());
    }

    @Test
    @DisplayName("요청 본문에 provider가 anthropic 하나, allow_fallbacks false로 고정되고 최상위 cache_control만 있음")
    void 요청_본문에_provider가_anthropic_하나_allow_fallbacks_false로_고정되고_최상위_cache_control만_있음() throws Exception {
        JsonNode body = send();

        assertThat(body.get("provider").get("order")).hasSize(1);
        assertThat(body.get("provider").get("order").get(0).asString()).isEqualTo("anthropic");
        assertThat(body.get("provider").get("allow_fallbacks").asBoolean()).isFalse();
        assertThat(body.has("cache_control")).isTrue();
        assertThat(body.get("messages").toString()).doesNotContain("cache_control");
    }

    @Test
    @DisplayName("분류 호출 요청 본문에도 provider 고정과 최상위 cache_control과 모델이 있고 max_tokens가 16임")
    void 분류_호출_요청_본문에도_provider_고정과_최상위_cache_control과_모델이_있고_max_tokens가_16임() throws Exception {
        answer = "IN_SCOPE";
        runner().run(context -> new TopicClassifier(
                        context.getBean(ChatClient.Builder.class), context.getBean(ChatProperties.class))
                .classify("질문", List.of()));

        JsonNode body = new ObjectMapper().readTree(requestBody.get());
        assertThat(body.get("provider").get("order").get(0).asString()).isEqualTo("anthropic");
        assertThat(body.get("provider").get("allow_fallbacks").asBoolean()).isFalse();
        assertThat(body.has("cache_control")).isTrue();
        assertThat(body.get("model").asString()).isEqualTo("anthropic/claude-haiku-5.5");
        assertThat(body.get("max_tokens").asInt()).isEqualTo(16);
    }

    @Test
    @DisplayName("모델은 설정 jipsee.chat.model 하나이고 기본값은 anthropic/claude-haiku-5.5임")
    void 모델은_설정_jipsee_chat_model_하나이고_기본값은_anthropic_claude_haiku_5_5임() throws Exception {
        assertThat(send().get("model").asString()).isEqualTo("anthropic/claude-haiku-5.5");
        assertThat(send("jipsee.chat.model=anthropic/claude-sonnet-5.5")
                        .get("model")
                        .asString())
                .isEqualTo("anthropic/claude-sonnet-5.5");
    }
}
