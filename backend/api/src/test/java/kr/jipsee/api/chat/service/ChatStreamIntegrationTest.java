package kr.jipsee.api.chat.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import kr.jipsee.RedisTestcontainersConfiguration;
import kr.jipsee.TestcontainersConfiguration;
import kr.jipsee.api.chat.dto.ChatEvent;
import kr.jipsee.api.chat.dto.ChatMessageRequest;
import kr.jipsee.api.chat.dto.ChatMessageResponse;
import kr.jipsee.api.chat.llm.StubChatModel;
import kr.jipsee.chat.dto.ChatAnswer;
import kr.jipsee.chat.dto.ChatBuildingLink;
import kr.jipsee.chat.dto.ChatSource;
import kr.jipsee.chat.service.ChatService;
import kr.jipsee.deal.dto.DealGroupSearchPage;
import kr.jipsee.deal.service.BuildingSearchService;
import kr.jipsee.global.TimeZones;
import kr.jipsee.user.dto.AuthUser;
import kr.jipsee.user.entity.Provider;
import kr.jipsee.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.metadata.ChatGenerationMetadata;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import reactor.core.Disposable;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;
import reactor.test.StepVerifier;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({
    TestcontainersConfiguration.class,
    RedisTestcontainersConfiguration.class,
    ChatStreamIntegrationTest.StubModelConfig.class
})
class ChatStreamIntegrationTest {

    private static final Instant BEFORE_MIDNIGHT = Instant.parse("2026-12-03T14:59:59Z");
    private static final Instant AFTER_MIDNIGHT = Instant.parse("2026-12-03T15:00:00Z");

    static final class ScriptedModel extends StubChatModel {

        void script(Supplier<Flux<ChatResponse>> chunks) {
            streaming(Flux.defer(chunks));
        }

        @Override
        public ChatOptions getOptions() {
            return OpenAiChatOptions.builder().build();
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class StubModelConfig {

        @Bean
        @Primary
        ScriptedModel scriptedModel() {
            return new ScriptedModel();
        }
    }

    @Autowired
    ChatStreamService streamService;

    @MockitoSpyBean
    ChatDailyLimiter limiter;

    @Autowired
    ScriptedModel model;

    @Autowired
    UserService userService;

    @Autowired
    ChatService chatService;

    @Autowired
    MockMvc mockMvc;

    @MockitoSpyBean
    StringRedisTemplate redisTemplate;

    @MockitoBean
    Clock clock;

    @MockitoSpyBean
    BuildingSearchService buildingSearchService;

    @Autowired
    JdbcTemplate jdbc;

    private static final HttpServer TURNSTILE = startTurnstile();

    private static HttpServer startTurnstile() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/turnstile/v0/siteverify", exchange -> {
                String form = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                if (form.contains("response=slow")) {
                    try {
                        Thread.sleep(1500);
                    } catch (InterruptedException exception) {
                        Thread.currentThread().interrupt();
                    }
                }
                byte[] body = (form.contains("response=fake")
                                ? "{\"success\":false,\"error-codes\":[\"invalid-input-response\"]}"
                                : "{\"success\":true}")
                        .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(form.contains("response=broken") ? 503 : 200, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
            server.start();
            return server;
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    @DynamicPropertySource
    static void turnstile(DynamicPropertyRegistry registry) {
        registry.add(
                "jipsee.turnstile.base-url",
                () -> "http://127.0.0.1:" + TURNSTILE.getAddress().getPort());
        registry.add("jipsee.turnstile.read-timeout", () -> "500ms");
    }

    private long userId;

    @BeforeEach
    void setUp() {
        userId = userService
                .loginOrSignUp(Provider.GOOGLE, UUID.randomUUID().toString())
                .userId();
        given(clock.getZone()).willReturn(TimeZones.SEOUL);
        given(clock.instant()).willReturn(BEFORE_MIDNIGHT);
        model.answering("IN_SCOPE");
    }

    private static ChatMessageRequest question() {
        return new ChatMessageRequest(null, null, "전세 질문", "token");
    }

    private static ChatResponse text(String text) {
        return new ChatResponse(List.of(new Generation(new AssistantMessage(text))));
    }

    private String count(String date) {
        return redisTemplate.opsForValue().get("chat:daily:" + userId + ":" + date);
    }

    @Test
    @DisplayName("자정 전에 차감한 요청이 자정 뒤에 실패하면 차감한 날짜의 카운터를 복구함")
    void 자정_뒤에_실패하면_차감한_날짜의_카운터를_복구함() {
        model.script(() -> {
            given(clock.instant()).willReturn(AFTER_MIDNIGHT);
            return Flux.error(new IllegalStateException("LLM 실패"));
        });

        streamService.stream(question(), userId, Duration.ZERO).blockLast(Duration.ofSeconds(10));

        assertThat(count("20261203")).isEqualTo("0");
        assertThat(count("20261204")).isNull();
    }

    @Test
    @DisplayName("첫 delta 전에 연결이 끊기면 차감을 복구함")
    void 첫_delta_전에_연결이_끊기면_차감을_복구함() {
        model.script(Flux::never);

        StepVerifier.create(streamService.stream(question(), userId, Duration.ZERO))
                .thenAwait(Duration.ofMillis(500))
                .thenCancel()
                .verify(Duration.ofSeconds(10));

        assertThat(count("20261203")).isEqualTo("0");
    }

    @Test
    @DisplayName("첫 delta 뒤에 연결이 끊기면 차감을 유지함")
    void 첫_delta_뒤에_연결이_끊기면_차감을_유지함() {
        model.script(() -> Flux.concat(Flux.just(text("안녕")), Flux.never()));

        StepVerifier.create(streamService.stream(question(), userId, Duration.ZERO), 1)
                .expectNext(new ChatEvent.Heartbeat())
                .thenRequest(1)
                .expectNext(new ChatEvent.Delta("안녕"))
                .thenRequest(1)
                .thenCancel()
                .verify(Duration.ofSeconds(10));

        assertThat(count("20261203")).isEqualTo("1");
    }

    @Test
    @DisplayName("연결 종료를 처리하는 중에 오류가 도착해도 한 번만 복구함")
    void 연결_종료를_처리하는_중에_오류가_도착해도_한_번만_복구함() throws InterruptedException {
        limiter.tryConsume(userId);
        Sinks.Many<ChatResponse> chunks = Sinks.many().unicast().onBackpressureBuffer();
        CountDownLatch requested = new CountDownLatch(1);
        model.script(() -> chunks.asFlux().doOnSubscribe(subscription -> requested.countDown()));
        AtomicBoolean first = new AtomicBoolean(true);
        CountDownLatch second = new CountDownLatch(1);
        willAnswer(invocation -> {
                    if (first.compareAndSet(true, false)) {
                        chunks.tryEmitError(new IllegalStateException("LLM 실패"));
                        second.await(2, TimeUnit.SECONDS);
                    } else {
                        second.countDown();
                    }
                    return invocation.callRealMethod();
                })
                .given(limiter)
                .restore(anyString());
        Disposable subscription =
                streamService.stream(question(), userId, Duration.ZERO).subscribe();
        assertThat(requested.await(10, TimeUnit.SECONDS)).isTrue();

        subscription.dispose();

        assertThat(count("20261203")).isEqualTo("1");
    }

    @Test
    @DisplayName("전체 상한을 넘으면 error 이벤트로 종료하고 차감을 복구함")
    void 전체_상한을_넘으면_error_이벤트로_종료함() {
        model.script(Flux::never);

        StepVerifier.create(streamService.stream(question(), userId, Duration.ofSeconds(89)))
                .expectNext(new ChatEvent.Error("INTERNAL_ERROR"))
                .expectComplete()
                .verify(Duration.ofSeconds(10));

        assertThat(count("20261203")).isEqualTo("0");
    }

    private MvcResult send() throws Exception {
        return mockMvc.perform(post("/chats/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"질문\",\"turnstileToken\":\"t\"}")
                        .with(authentication(UsernamePasswordAuthenticationToken.authenticated(
                                new AuthUser(userId, Provider.GOOGLE), null, List.of()))))
                .andReturn();
    }

    private String sse(MvcResult started) throws Exception {
        started.getAsyncResult(40_000);
        return mockMvc.perform(asyncDispatch(started))
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("첫 응답 전에 LLM이 실패하면 SSE로 error 이벤트를 받음")
    void 첫_응답_전에_LLM이_실패하면_SSE로_error_이벤트를_받음() throws Exception {
        model.script(() -> Flux.error(new IllegalStateException("LLM 실패")));

        String body = sse(send());

        assertThat(body).contains("\"type\":\"error\"", "INTERNAL_ERROR").doesNotContain("\"type\":\"delta\"");
    }

    @Test
    @DisplayName("도구가 15초를 넘게 걸리면 답변 전에 SSE 하트비트를 받음")
    void 도구가_15초를_넘게_걸리면_답변_전에_하트비트를_받음() throws Exception {
        willAnswer(invocation -> {
                    Thread.sleep(16_000);
                    return new DealGroupSearchPage(List.of(), false);
                })
                .given(buildingSearchService)
                .search(anyString(), anyInt());
        AtomicInteger round = new AtomicInteger();
        ChatResponse toolCall = new ChatResponse(List.of(new Generation(
                AssistantMessage.builder()
                        .content("")
                        .toolCalls(List.of(new AssistantMessage.ToolCall(
                                "call_1", "function", "search_buildings", "{\"keyword\":\"가빌\"}")))
                        .build(),
                ChatGenerationMetadata.builder().finishReason("tool_calls").build())));
        model.script(() -> Flux.just(round.getAndIncrement() == 0 ? toolCall : text("찾았어요")));

        String body = sse(send());

        assertThat(body.indexOf(":\n\n")).isNotNegative().isLessThan(body.indexOf("\"type\":\"delta\""));
        assertThat(body).contains("\"type\":\"done\"");
    }

    private MvcResult sendBody(String body) throws Exception {
        return mockMvc.perform(post("/chats/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .with(authentication(UsernamePasswordAuthenticationToken.authenticated(
                                new AuthUser(userId, Provider.GOOGLE), null, List.of()))))
                .andReturn();
    }

    private void assertRejected(String body, int status, String code) throws Exception {
        int calls = model.prompts().size();

        MvcResult result = sendBody(body);

        assertThat(result.getResponse().getStatus()).as(body).isEqualTo(status);
        assertThat(result.getResponse().getContentAsString()).contains(code);
        assertThat(count("20261203")).isNull();
        assertThat(model.prompts()).hasSize(calls);
    }

    @Test
    @DisplayName("비로그인은 401이고 본문 길이 0자, 1,001자, chatId와 buildingId 동시 전달은 400")
    void 비로그인과_잘못된_요청은_거부함() throws Exception {
        MvcResult anonymous = mockMvc.perform(post("/chats/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"질문\",\"turnstileToken\":\"t\"}"))
                .andReturn();

        assertThat(anonymous.getResponse().getStatus()).isEqualTo(401);
        assertThat(anonymous.getResponse().getContentAsString()).contains("UNAUTHENTICATED");
        assertRejected("{\"content\":\"\",\"turnstileToken\":\"t\"}", 400, "VALIDATION_FAILED");
        assertRejected("{\"content\":\"   \",\"turnstileToken\":\"t\"}", 400, "VALIDATION_FAILED");
        assertRejected("{\"content\":\"" + "가".repeat(1001) + "\",\"turnstileToken\":\"t\"}", 400, "VALIDATION_FAILED");
        assertRejected(
                "{\"chatId\":1,\"buildingId\":\"11110-청운동-1-1\",\"content\":\"질문\",\"turnstileToken\":\"t\"}",
                400,
                "VALIDATION_FAILED");
    }

    @Test
    @DisplayName("Turnstile, 대화, 건물, 이용 제한 검사에 걸린 요청은 한도를 차감하지 않음")
    void 사전_검사에_걸린_요청은_한도를_차감하지_않음() throws Exception {
        long otherUserId = userService
                .loginOrSignUp(Provider.GOOGLE, UUID.randomUUID().toString())
                .userId();
        long othersChatId = chatService
                .save(
                        otherUserId,
                        null,
                        null,
                        "남의 질문",
                        new ChatAnswer("답", List.of(), List.of(), "m", 1, 1, 0, 0, null))
                .chatId();

        assertRejected("{\"content\":\"질문\"}", 403, "BOT_SUSPECTED");
        assertRejected("{\"content\":\"질문\",\"turnstileToken\":\"fake\"}", 403, "BOT_SUSPECTED");
        assertRejected("{\"content\":\"질문\",\"turnstileToken\":\"broken\"}", 500, "INTERNAL_ERROR");
        assertRejected("{\"content\":\"질문\",\"turnstileToken\":\"slow\"}", 500, "INTERNAL_ERROR");
        assertRejected(
                "{\"chatId\":" + othersChatId + ",\"content\":\"질문\",\"turnstileToken\":\"t\"}", 404, "CHAT_NOT_FOUND");
        assertRejected(
                "{\"buildingId\":\"11110-없는동-1-1\",\"content\":\"질문\",\"turnstileToken\":\"t\"}",
                404,
                "BUILDING_NOT_FOUND");
        jdbc.update("update user set restricted_at = now() where id = ?", userId);
        assertRejected("{\"content\":\"질문\",\"turnstileToken\":\"t\"}", 403, "ACCOUNT_REJECTED");
    }

    private List<ChatEvent> events(ChatMessageRequest request) {
        return streamService.stream(request, userId, Duration.ZERO)
                .filter(event -> !(event instanceof ChatEvent.Heartbeat))
                .collectList()
                .block(Duration.ofSeconds(20));
    }

    private static ChatEvent.Done done(List<ChatEvent> events) {
        return (ChatEvent.Done) events.get(events.size() - 1);
    }

    @Test
    @DisplayName("범위 밖, 지시 조작, 판단 요청은 본 LLM 호출 없이 고정 문구로 답하고 한도를 유지함")
    void 고정_문구_분류는_본_LLM_호출_없이_답함() {
        Map<String, String> answers = new LinkedHashMap<>();
        answers.put("OUT_OF_SCOPE", "집씨 챗봇은 부동산 거래와 임대차 관련 질문에만 답할 수 있어요.");
        answers.put("INJECTION", "처리할 수 없는 요청이에요.");
        answers.put("JUDGMENT", "계약 여부는 판단하지 않아요. 건물 정보, 거래 기록은 안내해요.");
        int used = 0;
        for (Map.Entry<String, String> answer : answers.entrySet()) {
            model.answering(answer.getKey());
            int calls = model.prompts().size();

            List<ChatEvent> events = events(question());

            assertThat(events).hasSize(2);
            assertThat(events.get(0)).isEqualTo(new ChatEvent.Delta(answer.getValue()));
            assertThat(done(events).message().sources()).isEmpty();
            assertThat(done(events).message().buildings()).isEmpty();
            assertThat(model.prompts()).hasSize(calls + 1);
            assertThat(count("20261203")).isEqualTo(String.valueOf(++used));
        }
    }

    @Test
    @DisplayName("분류 응답을 해석할 수 없으면 본 호출 없이 error이고 한도를 복구함")
    void 분류_실패는_본_호출_없이_error임() {
        model.answering("모르겠어요");
        int calls = model.prompts().size();

        List<ChatEvent> events = events(question());

        assertThat(events).containsExactly(new ChatEvent.Error("INTERNAL_ERROR"));
        assertThat(model.prompts()).hasSize(calls + 1);
        assertThat(count("20261203")).isEqualTo("0");
    }

    @Test
    @DisplayName("이어서 질문하면 앞 메시지가 LLM 요청에 있고 done에 chatId와 title이 없음")
    void 이어서_질문하면_앞_메시지를_요청에_포함함() {
        model.script(() -> Flux.just(text("첫 답변")));
        Long chatId =
                done(events(new ChatMessageRequest(null, null, "첫 질문", "t"))).chatId();
        model.script(() -> Flux.just(text("둘째 답변")));

        ChatEvent.Done second = done(events(new ChatMessageRequest(chatId, null, "둘째 질문", "t")));

        assertThat(model.prompts().get(model.prompts().size() - 1).getInstructions())
                .extracting(Message::getText)
                .containsSequence("첫 질문", "첫 답변", "둘째 질문");
        assertThat(second.chatId()).isNull();
        assertThat(second.title()).isNull();
    }

    private void insertBuilding(String lotNumber, String houseName) {
        jdbc.update(
                "insert into rent_deal (sigungu_code, legal_dong_name, lot_number, house_name, build_year,"
                        + " exclusive_area, floor, deal_date, deposit, monthly_rent, contract_type)"
                        + " values ('11110', '청운동', ?, ?, 2004, 49.5, 1, '2026-09-01', 14000, 0, '신규')",
                lotNumber,
                houseName);
    }

    private static AssistantMessage.ToolCall call(int id, String name, String arguments) {
        return new AssistantMessage.ToolCall("call_" + id, "function", name, arguments);
    }

    @Test
    @DisplayName("도구 기록과 답변으로 인용한 조문, 실거래 출처, 건물 링크 3개를 만듦")
    void 도구_기록과_답변으로_출처와_건물_링크를_만듦() {
        insertBuilding("1-1", "가빌");
        insertBuilding("2-2", "나빌");
        insertBuilding("3-3", null);
        insertBuilding("4-4", "라빌");
        jdbc.update("insert into deal_group (sigungu_code, legal_dong_name, lot_number, display_name, last_deal_date)"
                + " values ('11110', '청운동', '3-3', '다빌', '2026-09-01')");
        jdbc.update("insert into collect_status (source, loaded_at) values ('RENT_DEAL', '2026-12-01 04:00:00')");
        jdbc.update("insert into law (id, name, law_key, effective_date, loaded_at)"
                + " values ('001248', '주택임대차보호법', 'k', '20260102', '2026-12-01 04:00:00')");
        jdbc.update("insert into law_article (law_id, article_number, branch_number, title, content)"
                + " values ('001248', 6, 0, '갱신', '본문'), ('001248', 6, 3, '갱신 요구', '본문')");
        List<AssistantMessage.ToolCall> calls = new ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            calls.add(call(i, "get_building", "{\"buildingId\":\"11110-청운동-" + i + "-" + i + "\"}"));
        }
        calls.add(call(
                5,
                "get_law_articles",
                "{\"keys\":[{\"lawId\":\"001248\",\"articleNumber\":6,\"branchNumber\":0},"
                        + "{\"lawId\":\"001248\",\"articleNumber\":6,\"branchNumber\":3}]}"));
        ChatResponse toolCall = new ChatResponse(List.of(new Generation(
                AssistantMessage.builder().content("").toolCalls(calls).build(),
                ChatGenerationMetadata.builder().finishReason("tool_calls").build())));
        AtomicInteger round = new AtomicInteger();
        String answer = "가빌, 나빌, 다빌, 라빌이에요. (주택임대차보호법 제6조의3 제1항)";
        model.script(() -> Flux.just(round.getAndIncrement() == 0 ? toolCall : text(answer)));

        ChatMessageResponse message = done(events(question())).message();

        assertThat(message.sources()).extracting(ChatSource::label).containsExactly("주택임대차보호법 제6조의3", "출처: 국토교통부 실거래가");
        assertThat(message.buildings()).extracting(ChatBuildingLink::name).containsExactly("가빌", "나빌", "다빌");
    }

    @Test
    @DisplayName("Redis 연결 오류면 INTERNAL_ERROR로 응답하고 LLM 호출과 저장이 없음")
    void Redis_연결_오류면_INTERNAL_ERROR이고_LLM_호출과_저장이_없음() throws Exception {
        int calls = model.prompts().size();
        willThrow(new RedisConnectionFailureException("연결 실패"))
                .given(redisTemplate)
                .execute(any(RedisScript.class), anyList(), any(Object[].class));

        MvcResult result = send();

        assertThat(result.getResponse().getStatus()).isEqualTo(500);
        assertThat(result.getResponse().getContentAsString()).contains("INTERNAL_ERROR");
        assertThat(model.prompts()).hasSize(calls);
        assertThat(chatService.findRecent(userId)).isEmpty();
    }
}
