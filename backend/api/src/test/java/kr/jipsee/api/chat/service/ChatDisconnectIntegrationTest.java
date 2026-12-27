package kr.jipsee.api.chat.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.Mockito.times;

import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import kr.jipsee.RedisTestcontainersConfiguration;
import kr.jipsee.TestcontainersConfiguration;
import kr.jipsee.api.chat.client.TurnstileClient;
import kr.jipsee.api.chat.client.TurnstileResult;
import kr.jipsee.api.chat.dto.ChatEvent;
import kr.jipsee.api.chat.dto.ChatMessageRequest;
import kr.jipsee.chat.service.ChatService;
import kr.jipsee.global.TimeZones;
import kr.jipsee.user.dto.AuthUser;
import kr.jipsee.user.entity.Provider;
import kr.jipsee.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.session.Session;
import org.springframework.session.SessionRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import reactor.core.Disposable;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import({
    TestcontainersConfiguration.class,
    RedisTestcontainersConfiguration.class,
    ChatStreamIntegrationTest.StubModelConfig.class
})
@Timeout(60)
class ChatDisconnectIntegrationTest {

    @LocalServerPort
    int port;

    @Autowired
    ChatStreamIntegrationTest.ScriptedModel model;

    @Autowired
    ChatStreamService streamService;

    @Autowired
    UserService userService;

    @Autowired
    SessionRepository<? extends Session> sessionRepository;

    @Autowired
    StringRedisTemplate redisTemplate;

    @MockitoBean
    TurnstileClient turnstileClient;

    @MockitoSpyBean
    ChatDailyLimiter limiter;

    @MockitoSpyBean
    ChatService chatService;

    private long userId;

    @BeforeEach
    void setUp() {
        userId = userService
                .loginOrSignUp(Provider.GOOGLE, UUID.randomUUID().toString())
                .userId();
        given(turnstileClient.verify(any())).willReturn(TurnstileResult.PASSED);
        model.answering("IN_SCOPE");
    }

    @Test
    @DisplayName("하트비트 전에 연결이 끊긴 뒤 첫 delta가 생성되면 차감을 1회 복구하고 LLM 구독을 취소함")
    void 연결이_끊긴_뒤_첫_delta가_생성되면_차감을_1회_복구하고_LLM_구독을_취소함() throws Exception {
        Sinks.Many<ChatResponse> chunks = Sinks.many().unicast().onBackpressureBuffer();
        CountDownLatch subscribed = new CountDownLatch(1);
        CountDownLatch cancelled = new CountDownLatch(1);
        model.script(() -> chunks.asFlux()
                .doOnSubscribe(subscription -> subscribed.countDown())
                .doOnCancel(cancelled::countDown));

        try (Socket socket = new Socket("127.0.0.1", port)) {
            sendQuestion(socket);
            assertThat(subscribed.await(10, TimeUnit.SECONDS)).isTrue();
        }
        Thread.sleep(500);
        chunks.tryEmitNext(text("늦은 답"));

        assertThat(cancelled.await(40, TimeUnit.SECONDS)).isTrue();
        awaitUntil(() -> "0".equals(count()));
        then(limiter).should(times(1)).restore(any());
        assertThat(chatService.findRecent(userId)).isEmpty();
    }

    @Test
    @DisplayName("LLM이 응답하지 않는 중에 연결이 끊기면 하트비트에서 감지해 차감을 1회 복구하고 LLM 구독을 취소함")
    void LLM이_응답하지_않는_중에_연결이_끊기면_차감을_1회_복구하고_LLM_구독을_취소함() throws Exception {
        CountDownLatch subscribed = new CountDownLatch(1);
        CountDownLatch cancelled = new CountDownLatch(1);
        model.script(() -> Flux.<ChatResponse>never()
                .doOnSubscribe(subscription -> subscribed.countDown())
                .doOnCancel(cancelled::countDown));

        try (Socket socket = new Socket("127.0.0.1", port)) {
            sendQuestion(socket);
            assertThat(subscribed.await(10, TimeUnit.SECONDS)).isTrue();
        }

        assertThat(cancelled.await(50, TimeUnit.SECONDS)).isTrue();
        awaitUntil(() -> "0".equals(count()));
        then(limiter).should(times(1)).restore(any());
    }

    @Test
    @DisplayName("저장 중에 전체 상한이 지나면 error만 보내고 저장하지 않음")
    void 저장_중에_전체_상한이_지나면_error만_보내고_저장하지_않음() throws Exception {
        SlowSave save = slowSave(Duration.ofSeconds(5));
        model.script(() -> Flux.just(text("답")));

        List<ChatEvent> events = streamService.stream(question(), userId, Duration.ofSeconds(86))
                .collectList()
                .block(Duration.ofSeconds(20));

        assertThat(save.finished().await(10, TimeUnit.SECONDS)).isTrue();
        Thread.sleep(500);
        assertThat(events).anyMatch(ChatEvent.Error.class::isInstance).noneMatch(ChatEvent.Done.class::isInstance);
        assertThat(chatService.findRecent(userId)).isEmpty();
    }

    @Test
    @DisplayName("저장 중에 연결이 끊기면 저장하지 않음")
    void 저장_중에_연결이_끊기면_저장하지_않음() throws Exception {
        SlowSave save = slowSave(Duration.ofSeconds(2));
        model.script(() -> Flux.just(text("답")));

        Disposable subscription =
                streamService.stream(question(), userId, Duration.ZERO).subscribe();
        assertThat(save.started().await(20, TimeUnit.SECONDS)).isTrue();
        subscription.dispose();

        assertThat(save.finished().await(10, TimeUnit.SECONDS)).isTrue();
        Thread.sleep(500);
        assertThat(chatService.findRecent(userId)).isEmpty();
    }

    private record SlowSave(CountDownLatch started, CountDownLatch finished) {}

    private SlowSave slowSave(Duration delay) {
        SlowSave save = new SlowSave(new CountDownLatch(1), new CountDownLatch(1));
        willAnswer(invocation -> {
                    save.started().countDown();
                    long until = System.nanoTime() + delay.toNanos();
                    boolean interrupted = false;
                    while (System.nanoTime() < until) {
                        interrupted |= Thread.interrupted();
                        Thread.onSpinWait();
                    }
                    try {
                        return invocation.callRealMethod();
                    } finally {
                        save.finished().countDown();
                        if (interrupted) {
                            Thread.currentThread().interrupt();
                        }
                    }
                })
                .given(chatService)
                .save(any(Long.class), any(), any(), any(), any());
        return save;
    }

    private static ChatMessageRequest question() {
        return new ChatMessageRequest(null, null, "전세 질문", "token");
    }

    private static ChatResponse text(String text) {
        return new ChatResponse(List.of(new Generation(new AssistantMessage(text))));
    }

    private void sendQuestion(Socket socket) throws IOException {
        byte[] body = "{\"content\":\"전세 질문\",\"turnstileToken\":\"token\"}".getBytes(StandardCharsets.UTF_8);
        String head = "POST /chats/messages HTTP/1.1\r\nHost: localhost\r\nCookie: " + sessionCookie()
                + "\r\nContent-Type: application/json\r\nContent-Length: " + body.length + "\r\n\r\n";
        socket.getOutputStream().write(head.getBytes(StandardCharsets.UTF_8));
        socket.getOutputStream().write(body);
        socket.getOutputStream().flush();
    }

    @SuppressWarnings("unchecked")
    private String sessionCookie() {
        SessionRepository<Session> repository = (SessionRepository<Session>) sessionRepository;
        Session session = repository.createSession();
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                new AuthUser(userId, Provider.GOOGLE), null, List.of()));
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
        repository.save(session);
        return "SESSION=" + Base64.getEncoder().encodeToString(session.getId().getBytes(StandardCharsets.UTF_8));
    }

    private String count() {
        String date = LocalDate.now(TimeZones.SEOUL).format(DateTimeFormatter.BASIC_ISO_DATE);
        return redisTemplate.opsForValue().get("chat:daily:" + userId + ":" + date);
    }

    private static void awaitUntil(BooleanSupplier condition) throws InterruptedException {
        for (int attempt = 0; attempt < 100 && !condition.getAsBoolean(); attempt++) {
            Thread.sleep(100);
        }
        assertThat(condition.getAsBoolean()).isTrue();
    }
}
