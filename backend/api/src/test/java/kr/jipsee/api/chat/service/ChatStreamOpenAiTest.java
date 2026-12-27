package kr.jipsee.api.chat.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import kr.jipsee.api.chat.config.ChatLlmConfig;
import kr.jipsee.api.chat.config.ChatProperties;
import kr.jipsee.api.chat.dto.ChatEvent;
import kr.jipsee.api.chat.dto.ChatMessageRequest;
import kr.jipsee.chat.dto.ChatAnswer;
import kr.jipsee.chat.dto.ChatMessageView;
import kr.jipsee.chat.dto.ChatSources;
import kr.jipsee.chat.dto.SavedChat;
import kr.jipsee.chat.entity.ChatRole;
import kr.jipsee.chat.service.ChatService;
import kr.jipsee.chat.service.ChatSourceGenerator;
import kr.jipsee.deal.dto.DealGroupSearchPage;
import kr.jipsee.deal.service.BuildingSearchService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ChatStreamOpenAiTest {

    private static final String LIMIT_KEY = "chat:daily:7:20261227";
    private static final ChatProperties PROPERTIES = new ChatProperties("anthropic/claude-haiku-5.5", true);

    @Mock
    private ChatDailyLimiter limiter;

    @Mock
    private TopicClassifier classifier;

    @Mock
    private ChatPromptFactory promptFactory;

    @Mock
    private ChatToolsFactory toolsFactory;

    @Mock
    private ChatSourceGenerator sourceGenerator;

    @Mock
    private ChatService chatService;

    @Mock
    private BuildingSearchService buildingSearchService;

    private final Queue<List<String>> responses = new ConcurrentLinkedQueue<>();
    private final Queue<String> requests = new ConcurrentLinkedQueue<>();

    private HttpServer server;

    @Mock
    private PlatformTransactionManager transactionManager;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            requests.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            exchange.getResponseHeaders().add("Content-Type", "text/event-stream");
            exchange.sendResponseHeaders(200, 0);
            try (OutputStream body = exchange.getResponseBody()) {
                for (String chunk : responses.remove()) {
                    body.write(("data: " + chunk + "\n\n").getBytes(StandardCharsets.UTF_8));
                    body.flush();
                }
            }
        });
        server.start();
        given(limiter.tryConsume(7L)).willReturn(Optional.of(LIMIT_KEY));
        given(classifier.classify(any(), anyList(), any())).willReturn(TopicClass.IN_SCOPE);
        given(promptFactory.systemPrompt()).willReturn("시스템 프롬프트");
        given(toolsFactory.create()).willAnswer(invocation -> new ChatTools(buildingSearchService, null, null));
        given(sourceGenerator.generate(any(), any())).willReturn(new ChatSources(List.of(), List.of()));
        given(chatService.save(anyLong(), any(), any(), any(), any()))
                .willReturn(new SavedChat(
                        3L,
                        "제목",
                        true,
                        new ChatMessageView(
                                2L, ChatRole.ASSISTANT, "찾았어요", List.of(), List.of(), LocalDateTime.now())));
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private List<ChatEvent> ask() {
        OpenAiChatOptions options = OpenAiChatOptions.builder()
                .baseUrl("http://127.0.0.1:" + server.getAddress().getPort())
                .apiKey("test-key")
                .model(PROPERTIES.model())
                .maxRetries(0)
                .build();
        OpenAiChatModel model = OpenAiChatModel.builder().options(options).build();
        ChatStreamService service = new ChatStreamService(
                ChatClient.builder(model)
                        .defaultOptions(ChatLlmConfig.options(PROPERTIES))
                        .defaultAdvisors(new ChatLimitAdvisor(), new UsageRecordingAdvisor()),
                limiter,
                classifier,
                promptFactory,
                toolsFactory,
                sourceGenerator,
                chatService,
                PROPERTIES,
                new TransactionTemplate(transactionManager));
        return service.stream(new ChatMessageRequest(null, null, "가빌 찾아줘", "token"), 7L, Duration.ZERO)
                .filter(event -> !(event instanceof ChatEvent.Heartbeat))
                .collectList()
                .block(Duration.ofSeconds(30));
    }

    private static String chunk(String delta, String finishReason) {
        return """
                {"id":"gen-1","object":"chat.completion.chunk","created":1,"model":"anthropic/claude-haiku-5.5",\
                "choices":[{"index":0,"delta":%s,"finish_reason":%s}]}""".formatted(delta, finishReason);
    }

    @Test
    @DisplayName("여러 조각으로 나뉜 도구 호출 인자는 합쳐져 도구가 1회 실행됨")
    void 나뉜_도구_호출_인자는_합쳐져_도구가_1회_실행됨() {
        given(buildingSearchService.search("가빌", 0)).willReturn(new DealGroupSearchPage(List.of(), false));
        responses.add(List.of(
                chunk("""
                        {"role":"assistant","tool_calls":[{"index":0,"id":"call_1","type":"function",\
                        "function":{"name":"search_buildings","arguments":""}}]}""", "null"),
                chunk("""
                        {"tool_calls":[{"index":0,"function":{"arguments":"{\\"keyw"}}]}""", "null"),
                chunk("""
                        {"tool_calls":[{"index":0,"function":{"arguments":"ord\\":\\"가"}}]}""", "null"),
                chunk("""
                        {"tool_calls":[{"index":0,"function":{"arguments":"빌\\"}"}}]}""", "null"),
                chunk("{}", "\"tool_calls\""),
                "[DONE]"));
        responses.add(List.of(chunk("""
                        {"role":"assistant","content":"찾았어요"}""", "null"), chunk("{}", "\"stop\""), "[DONE]"));

        List<ChatEvent> events = ask();

        then(buildingSearchService).should(times(1)).search("가빌", 0);
        assertThat(events).last().isInstanceOf(ChatEvent.Done.class);
    }

    @Test
    @DisplayName("첫 delta 뒤 공급자 오류는 error INTERNAL_ERROR로 끝나고 답변을 저장하지 않음")
    void 첫_delta_뒤_공급자_오류는_error로_끝나고_저장하지_않음() {
        responses.add(List.of(chunk("""
                        {"role":"assistant","content":"일부"}""", "null"), """
                {"id":"gen-1","object":"chat.completion.chunk","created":1,"model":"anthropic/claude-haiku-5.5",\
                "error":{"code":502,"message":"Provider disconnected unexpectedly"},\
                "choices":[{"index":0,"delta":{"content":""},"finish_reason":"error"}]}""", "[DONE]"));

        List<ChatEvent> events = ask();

        assertThat(events).containsExactly(new ChatEvent.Delta("일부"), new ChatEvent.Error("INTERNAL_ERROR"));
        then(chatService).should(never()).save(anyLong(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("도구를 3라운드 실행한 뒤의 호출은 도구 호출을 금지하고 모은 결과로 답함")
    void 도구_3라운드_뒤의_호출은_도구_호출을_금지함() {
        given(buildingSearchService.search("가빌", 0)).willReturn(new DealGroupSearchPage(List.of(), false));
        for (int round = 0; round < 3; round++) {
            responses.add(List.of(chunk("""
                            {"role":"assistant","tool_calls":[{"index":0,"id":"call_%d","type":"function",\
                            "function":{"name":"search_buildings","arguments":"{\\"keyword\\":\\"가빌\\"}"}}]}""".formatted(round), "null"), chunk("{}", "\"tool_calls\""), "[DONE]"));
        }
        responses.add(List.of(chunk("""
                        {"role":"assistant","content":"찾았어요"}""", "null"), chunk("{}", "\"stop\""), "[DONE]"));

        List<ChatEvent> events = ask();

        assertThat(events).last().isInstanceOf(ChatEvent.Done.class);
        assertThat(requests).hasSize(4);
        assertThat(requests.stream().limit(3)).noneMatch(body -> body.contains("\"tool_choice\":\"none\""));
        assertThat(requests.stream().skip(3)).allMatch(body -> body.contains("\"tool_choice\":\"none\""));
        assertThat(requests).allMatch(body -> body.contains("\"max_tokens\":2048"));
    }

    @Test
    @DisplayName("내용 조각 뒤 마지막 조각에 온 사용량의 캐시 쓰기 토큰과 cost를 저장함")
    void 내용_조각_뒤_마지막_조각의_캐시_쓰기_토큰과_cost를_저장함() {
        responses.add(List.of(chunk("""
                        {"role":"assistant","content":"찾았"}""", "null"), chunk("""
                        {"content":"어요"}""", "null"), chunk("{}", "\"stop\""), """
                {"id":"gen-1","object":"chat.completion.chunk","created":1,"model":"anthropic/claude-haiku-5.5",\
                "choices":[],"usage":{"prompt_tokens":100,"completion_tokens":5,"total_tokens":105,"cost":0.00012345,\
                "prompt_tokens_details":{"cached_tokens":0,"cache_write_tokens":7}}}""", "[DONE]"));

        ask();

        ArgumentCaptor<ChatAnswer> saved = ArgumentCaptor.forClass(ChatAnswer.class);
        then(chatService).should().save(anyLong(), any(), any(), any(), saved.capture());
        assertThat(saved.getValue().cacheWriteTokenCount()).isEqualTo(7);
        assertThat(saved.getValue().cost()).isEqualByComparingTo("0.00012345");
    }
}
