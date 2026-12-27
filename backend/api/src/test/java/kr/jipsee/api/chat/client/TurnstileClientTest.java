package kr.jipsee.api.chat.client;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import kr.jipsee.api.chat.config.TurnstileConfig;
import kr.jipsee.api.chat.config.TurnstileProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class TurnstileClientTest {

    private static final String SECRET = "1x0000000000000000000000000000000AA";
    private static final String PASSED_BODY =
            "{\"success\":true,\"challenge_ts\":\"2026-12-03T05:00:00Z\",\"hostname\":\"jipsee.link\",\"error-codes\":[],\"action\":\"\",\"cdata\":\"\"}";
    private static final String FAILED_BODY = "{\"success\":false,\"error-codes\":[\"invalid-input-response\"]}";

    private HttpServer server;
    private final AtomicInteger calls = new AtomicInteger();
    private final AtomicReference<String> requestBody = new AtomicReference<>();
    private final AtomicReference<String> requestContentType = new AtomicReference<>();
    private volatile int status = 200;
    private volatile String responseBody = PASSED_BODY;
    private volatile long delayMillis = 0;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/turnstile/v0/siteverify", exchange -> {
            calls.incrementAndGet();
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            requestContentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            try {
                Thread.sleep(delayMillis);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
            byte[] response = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private TurnstileClient client(String baseUrl, Duration readTimeout) {
        TurnstileProperties properties = new TurnstileProperties(baseUrl, SECRET, Duration.ofSeconds(1), readTimeout);
        RestClient restClient = new TurnstileConfig().turnstileRestClient(properties);
        return new TurnstileClient(restClient, properties);
    }

    private TurnstileClient client() {
        return client("http://127.0.0.1:" + server.getAddress().getPort(), Duration.ofSeconds(2));
    }

    @Test
    @DisplayName("성공 응답이면 통과하고 secret과 response만 폼으로 보내며 remoteip는 보내지 않음")
    void 성공_응답이면_통과하고_secret과_response만_폼으로_보냄() {
        TurnstileResult result = client().verify("token-1");

        assertThat(result).isEqualTo(TurnstileResult.PASSED);
        assertThat(requestContentType.get()).startsWith("application/x-www-form-urlencoded");
        assertThat(requestBody.get()).isEqualTo("secret=" + SECRET + "&response=token-1");
    }

    @Test
    @DisplayName("토큰이 없거나 빈 값이면 호출하지 않고 REJECTED를 반환함")
    void 토큰이_없거나_빈_값이면_호출하지_않고_REJECTED를_반환함() {
        TurnstileClient client = client();

        assertThat(client.verify(null)).isEqualTo(TurnstileResult.REJECTED);
        assertThat(client.verify("  ")).isEqualTo(TurnstileResult.REJECTED);
        assertThat(calls.get()).isZero();
    }

    @Test
    @DisplayName("실패 응답이면 REJECTED를 반환함")
    void 실패_응답이면_REJECTED를_반환함() {
        responseBody = FAILED_BODY;

        assertThat(client().verify("fake")).isEqualTo(TurnstileResult.REJECTED);
    }

    @Test
    @DisplayName("비밀 키 오류나 internal-error 코드면 UNAVAILABLE을 반환함")
    void 비밀_키_오류나_internal_error_코드면_UNAVAILABLE을_반환함() {
        for (String code : List.of("missing-input-secret", "invalid-input-secret", "internal-error")) {
            responseBody = "{\"success\":false,\"error-codes\":[\"" + code + "\"]}";

            assertThat(client().verify("token-1")).isEqualTo(TurnstileResult.UNAVAILABLE);
        }
    }

    @Test
    @DisplayName("400 응답의 비밀 키 오류 코드는 UNAVAILABLE을 반환함")
    void 상태_400_응답의_비밀_키_오류_코드는_UNAVAILABLE을_반환함() {
        status = 400;
        for (String code : List.of("missing-input-secret", "invalid-input-secret")) {
            responseBody = "{\"error-codes\":[\"" + code + "\"],\"success\":false,\"messages\":[]}";

            assertThat(client().verify("token-1")).isEqualTo(TurnstileResult.UNAVAILABLE);
        }
    }

    @Test
    @DisplayName("400 응답의 토큰 오류 코드는 REJECTED를 반환함")
    void 상태_400_응답의_토큰_오류_코드는_REJECTED를_반환함() {
        status = 400;
        responseBody = FAILED_BODY;

        assertThat(client().verify("fake")).isEqualTo(TurnstileResult.REJECTED);
    }

    @Test
    @DisplayName("토큰 판정이 없는 응답은 UNAVAILABLE을 반환함")
    void 토큰_판정이_없는_응답은_UNAVAILABLE을_반환함() {
        record Response(int status, String body) {}

        for (Response response : List.of(
                new Response(429, ""),
                new Response(403, "<html>forbidden</html>"),
                new Response(400, "{}"),
                new Response(200, "{\"success\":false,\"error-codes\":[]}"),
                new Response(
                        200, "{\"success\":false,\"error-codes\":[\"invalid-input-response\",\"bad-request\"]}"))) {
            status = response.status();
            responseBody = response.body();

            assertThat(client().verify("token-1")).isEqualTo(TurnstileResult.UNAVAILABLE);
        }
    }

    @Test
    @DisplayName("5xx 응답이면 UNAVAILABLE을 반환함")
    void 서버_오류_5xx_응답이면_UNAVAILABLE을_반환함() {
        status = 503;
        responseBody = "unavailable";

        assertThat(client().verify("token-1")).isEqualTo(TurnstileResult.UNAVAILABLE);
    }

    @Test
    @DisplayName("읽기 시간 초과면 UNAVAILABLE을 반환함")
    void 읽기_시간_초과면_UNAVAILABLE을_반환함() {
        delayMillis = 1500;
        TurnstileClient client =
                client("http://127.0.0.1:" + server.getAddress().getPort(), Duration.ofMillis(200));

        assertThat(client.verify("token-1")).isEqualTo(TurnstileResult.UNAVAILABLE);
    }

    @Test
    @DisplayName("연결에 실패하면 UNAVAILABLE을 반환함")
    void 연결에_실패하면_UNAVAILABLE을_반환함() {
        int port = server.getAddress().getPort();
        server.stop(0);

        assertThat(client("http://127.0.0.1:" + port, Duration.ofSeconds(2)).verify("token-1"))
                .isEqualTo(TurnstileResult.UNAVAILABLE);
    }

    @Test
    @DisplayName("설정의 문자열 표현에 비밀 키가 나타나지 않음")
    void 설정의_문자열_표현에_비밀_키가_나타나지_않음() {
        TurnstileProperties properties =
                new TurnstileProperties("http://127.0.0.1", SECRET, Duration.ofSeconds(1), Duration.ofSeconds(2));

        assertThat(properties.toString()).doesNotContain(SECRET).contains("secretKey=***");
    }
}
