package kr.jipsee.api.chat.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import kr.jipsee.api.chat.config.ChatProperties;
import kr.jipsee.api.chat.dto.ChatEvent;
import kr.jipsee.api.chat.dto.ChatMessageRequest;
import kr.jipsee.api.chat.llm.StubChatModel;
import kr.jipsee.chat.dto.ChatAnswer;
import kr.jipsee.chat.dto.ChatDetail;
import kr.jipsee.chat.dto.ChatMessageView;
import kr.jipsee.chat.dto.ChatSources;
import kr.jipsee.chat.dto.SavedChat;
import kr.jipsee.chat.entity.ChatRole;
import kr.jipsee.chat.service.ChatService;
import kr.jipsee.chat.service.ChatSourceGenerator;
import kr.jipsee.deal.dto.BuildingInfo;
import kr.jipsee.deal.dto.BuildingKey;
import kr.jipsee.deal.service.BuildingService;
import kr.jipsee.global.exception.BusinessException;
import kr.jipsee.global.exception.ErrorCode;
import kr.jipsee.law.service.LawService;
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
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ChatStreamServiceTest {

    private static final String LIMIT_KEY = "chat:daily:7:20261220";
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

    private final StubChatModel model = new StubChatModel();

    private ChatStreamService service;

    @Mock
    private PlatformTransactionManager transactionManager;

    @Mock
    private BuildingService buildingService;

    @Mock
    private LawService lawService;

    @BeforeEach
    void setUp() {
        given(limiter.tryConsume(7L)).willReturn(Optional.of(LIMIT_KEY));
        given(classifier.classify(any(), anyList(), any())).willReturn(TopicClass.IN_SCOPE);
        given(promptFactory.systemPrompt()).willReturn("시스템 프롬프트");
        given(toolsFactory.create()).willAnswer(invocation -> new ChatTools(null, null, null));
        given(sourceGenerator.generate(any(), any())).willReturn(new ChatSources(List.of(), List.of()));
        given(chatService.save(anyLong(), any(), any(), any(), any(ChatAnswer.class)))
                .willReturn(saved(true));
    }

    private ChatStreamService newService() {
        return new ChatStreamService(
                ChatClient.builder(model),
                limiter,
                classifier,
                promptFactory,
                toolsFactory,
                sourceGenerator,
                chatService,
                PROPERTIES,
                new TransactionTemplate(transactionManager));
    }

    private static ChatMessageRequest newChat() {
        return new ChatMessageRequest(null, null, "전세 질문", "token");
    }

    private static SavedChat saved(boolean created) {
        return new SavedChat(
                3L,
                "전세 질문",
                created,
                new ChatMessageView(
                        11L, ChatRole.ASSISTANT, "안녕하세요", List.of(), List.of(), LocalDateTime.of(2026, 12, 20, 10, 0)));
    }

    @Test
    @DisplayName("정상 질문은 delta 뒤 저장 성공 후 chatId와 title이 담긴 done이 오고 한도를 복구하지 않음")
    void 정상_질문은_delta_뒤_저장_성공_후_done이_오고_한도를_복구하지_않음() {
        model.streaming("안녕", "하세요");
        service = newService();

        List<ChatEvent> events = service.stream(newChat(), 7L, Duration.ZERO)
                .filter(event -> !(event instanceof ChatEvent.Heartbeat))
                .collectList()
                .block();

        assertThat(events).hasSize(3);
        assertThat(events.get(0)).isEqualTo(new ChatEvent.Delta("안녕"));
        assertThat(events.get(1)).isEqualTo(new ChatEvent.Delta("하세요"));
        assertThat(events.get(2)).isInstanceOfSatisfying(ChatEvent.Done.class, done -> {
            assertThat(done.message().content()).isEqualTo("안녕하세요");
            assertThat(done.chatId()).isEqualTo(3L);
            assertThat(done.title()).isEqualTo("전세 질문");
        });
        ArgumentCaptor<ChatAnswer> answer = ArgumentCaptor.forClass(ChatAnswer.class);
        then(chatService).should().save(eq(7L), eq(null), eq(null), eq("전세 질문"), answer.capture());
        assertThat(answer.getValue().content()).isEqualTo("안녕하세요");
        then(limiter).should(never()).restore(any());
    }

    @Test
    @DisplayName("기존 대화는 앞 메시지를 LLM 요청에 포함하고 done에 chatId와 title이 없음")
    void 기존_대화는_앞_메시지를_LLM_요청에_포함하고_done에_chatId와_title이_없음() {
        given(chatService.find(7L, 3L))
                .willReturn(new ChatDetail(
                        3L,
                        "제목",
                        null,
                        null,
                        LocalDateTime.of(2026, 12, 20, 9, 0),
                        List.of(
                                new ChatMessageView(
                                        1L,
                                        ChatRole.USER,
                                        "이전 질문",
                                        List.of(),
                                        List.of(),
                                        LocalDateTime.of(2026, 12, 20, 9, 0)),
                                new ChatMessageView(
                                        2L,
                                        ChatRole.ASSISTANT,
                                        "이전 답변",
                                        List.of(),
                                        List.of(),
                                        LocalDateTime.of(2026, 12, 20, 9, 0)))));
        given(chatService.save(anyLong(), any(), any(), any(), any(ChatAnswer.class)))
                .willReturn(saved(false));
        model.streaming("답변");
        service = newService();

        List<ChatEvent> events = service.stream(new ChatMessageRequest(3L, null, "추가 질문", "token"), 7L, Duration.ZERO)
                .collectList()
                .block();

        Prompt prompt = model.prompts().get(0);
        assertThat(prompt.getInstructions())
                .extracting(message -> message.getText())
                .containsSubsequence("이전 질문", "이전 답변", "추가 질문");
        assertThat(events.get(events.size() - 1)).isInstanceOfSatisfying(ChatEvent.Done.class, done -> {
            assertThat(done.chatId()).isNull();
            assertThat(done.title()).isNull();
        });
    }

    @Test
    @DisplayName("한도를 모두 쓴 사용자는 스트림 시작 전에 CHAT_DAILY_LIMIT 예외이고 LLM 호출이 없음")
    void 한도를_모두_쓴_사용자는_스트림_시작_전에_CHAT_DAILY_LIMIT_예외이고_LLM_호출이_없음() {
        given(limiter.tryConsume(7L)).willReturn(Optional.empty());
        service = newService();

        assertThatThrownBy(() -> service.stream(newChat(), 7L, Duration.ZERO))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.CHAT_DAILY_LIMIT));
        then(classifier).shouldHaveNoInteractions();
        assertThat(model.prompts()).isEmpty();
    }

    @Test
    @DisplayName("Redis 예외로 한도를 차감하지 못하면 예외가 전파되고 분류, LLM 호출, 저장이 없음")
    void Redis_예외로_한도를_차감하지_못하면_예외가_전파되고_분류_LLM_호출_저장이_없음() {
        given(limiter.tryConsume(7L)).willThrow(new RedisConnectionFailureException("연결 실패"));
        service = newService();

        assertThatThrownBy(() -> service.stream(newChat(), 7L, Duration.ZERO))
                .isInstanceOf(RedisConnectionFailureException.class);

        then(classifier).shouldHaveNoInteractions();
        assertThat(model.prompts()).isEmpty();
        then(chatService).should(never()).save(anyLong(), any(), any(), any(), any());
        then(limiter).should(never()).restore(any());
    }

    @Test
    @DisplayName("분류 실패는 본 호출 없이 error INTERNAL_ERROR이고 첫 delta 전이라 한도를 1회 복구함")
    void 분류_실패는_본_호출_없이_error이고_한도를_1회_복구함() {
        given(classifier.classify(any(), anyList(), any())).willThrow(new IllegalStateException("분류 실패"));
        service = newService();

        List<ChatEvent> events = service.stream(newChat(), 7L, Duration.ZERO)
                .filter(event -> !(event instanceof ChatEvent.Heartbeat))
                .collectList()
                .block();

        assertThat(events).containsExactly(new ChatEvent.Error("INTERNAL_ERROR"));
        assertThat(model.prompts()).isEmpty();
        then(limiter).should(times(1)).restore(LIMIT_KEY);
    }

    @Test
    @DisplayName("첫 응답 전에 LLM이 실패하면 error 뒤 종료하고 차감 1회를 복구하며 저장하지 않음")
    void 첫_응답_전에_LLM이_실패하면_error_뒤_종료하고_차감_1회를_복구하며_저장하지_않음() {
        model.streaming(Flux.error(new IllegalStateException("LLM 실패")));
        service = newService();

        List<ChatEvent> events = service.stream(newChat(), 7L, Duration.ZERO)
                .filter(event -> !(event instanceof ChatEvent.Heartbeat))
                .collectList()
                .block();

        assertThat(events).containsExactly(new ChatEvent.Error("INTERNAL_ERROR"));
        then(limiter).should(times(1)).restore(LIMIT_KEY);
        then(chatService).should(never()).save(anyLong(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("첫 delta 뒤 LLM이 실패하면 error만 오고 한도를 복구하지 않음")
    void 첫_delta_뒤_LLM이_실패하면_error만_오고_한도를_복구하지_않음() {
        model.streaming(Flux.concat(
                Flux.just(new ChatResponse(List.of(new Generation(new AssistantMessage("일부"))))),
                Flux.error(new IllegalStateException("중간 실패"))));
        service = newService();

        StepVerifier.create(
                        service.stream(newChat(), 7L, Duration.ZERO)
                                .filter(event -> !(event instanceof ChatEvent.Heartbeat)),
                        1)
                .expectNext(new ChatEvent.Delta("일부"))
                .thenRequest(1)
                .expectNext(new ChatEvent.Error("INTERNAL_ERROR"))
                .verifyComplete();

        then(limiter).should(never()).restore(any());
    }

    @Test
    @DisplayName("delta 없이 LLM이 완료하면 done과 저장 없이 error이고 차감 1회를 복구함")
    void delta_없이_LLM이_완료하면_저장_없이_error이고_차감을_복구함() {
        model.streaming("");
        service = newService();

        List<ChatEvent> events = service.stream(newChat(), 7L, Duration.ZERO)
                .filter(event -> !(event instanceof ChatEvent.Heartbeat))
                .collectList()
                .block();

        assertThat(events).containsExactly(new ChatEvent.Error("INTERNAL_ERROR"));
        then(limiter).should(times(1)).restore(LIMIT_KEY);
        then(chatService).should(never()).save(anyLong(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("공백 delta가 전달된 뒤 본문 없이 완료하면 저장 없이 error이고 한도를 복구하지 않음")
    void 공백_delta가_전달된_뒤_완료하면_저장_없이_error이고_복구하지_않음() {
        model.streaming("  ");
        service = newService();

        StepVerifier.create(
                        service.stream(newChat(), 7L, Duration.ZERO)
                                .filter(event -> !(event instanceof ChatEvent.Heartbeat)),
                        1)
                .expectNext(new ChatEvent.Delta("  "))
                .thenRequest(1)
                .expectNext(new ChatEvent.Error("INTERNAL_ERROR"))
                .verifyComplete();

        then(limiter).should(never()).restore(any());
        then(chatService).should(never()).save(anyLong(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("delta가 전달되기 전에 실패하면 LLM이 delta를 만들었어도 차감 1회를 복구함")
    void delta가_전달되기_전에_실패하면_차감을_복구함() {
        model.streaming(Flux.concat(
                Flux.just(new ChatResponse(List.of(new Generation(new AssistantMessage("일부"))))),
                Flux.error(new IllegalStateException("중간 실패"))));
        service = newService();

        service.stream(newChat(), 7L, Duration.ZERO).collectList().block();

        then(limiter).should(times(1)).restore(LIMIT_KEY);
    }

    @Test
    @DisplayName("저장이 실패하면 done 없이 error이고 delta가 이미 전달됐으므로 복구하지 않음")
    void 저장이_실패하면_done_없이_error이고_복구하지_않음() {
        given(chatService.save(anyLong(), any(), any(), any(), any(ChatAnswer.class)))
                .willThrow(new IllegalStateException("저장 실패"));
        model.streaming("답");
        service = newService();

        StepVerifier.create(
                        service.stream(newChat(), 7L, Duration.ZERO)
                                .filter(event -> !(event instanceof ChatEvent.Heartbeat)),
                        1)
                .expectNext(new ChatEvent.Delta("답"))
                .thenRequest(1)
                .expectNext(new ChatEvent.Error("INTERNAL_ERROR"))
                .verifyComplete();

        then(limiter).should(never()).restore(any());
    }

    @Test
    @DisplayName("고정 문구 분류는 delta 한 번과 done이고 본 LLM을 호출하지 않으며 한도를 복구하지 않음")
    void 고정_문구_분류는_delta_한_번과_done이고_본_LLM을_호출하지_않으며_한도를_복구하지_않음() {
        given(classifier.classify(any(), anyList(), any())).willReturn(TopicClass.OUT_OF_SCOPE);
        service = newService();

        List<ChatEvent> events = service.stream(newChat(), 7L, Duration.ZERO)
                .filter(event -> !(event instanceof ChatEvent.Heartbeat))
                .collectList()
                .block();

        assertThat(events.get(0)).isEqualTo(new ChatEvent.Delta("집씨 챗봇은 부동산 거래와 임대차 관련 질문에만 답할 수 있어요."));
        assertThat(events.get(1)).isInstanceOf(ChatEvent.Done.class);
        assertThat(model.prompts()).isEmpty();
        then(limiter).should(never()).restore(any());
    }

    @Test
    @DisplayName("LLM 대기가 15초를 넘기면 하트비트가 오고 90초를 넘기면 error 뒤 종료하며 차감 1회를 복구함")
    void LLM_대기가_15초를_넘기면_하트비트가_오고_90초를_넘기면_error_뒤_종료하며_차감_1회를_복구함() {
        model.streaming(Flux.never());
        StepVerifier.withVirtualTime(() -> {
                    service = newService();
                    return service.stream(newChat(), 7L, Duration.ZERO);
                })
                .expectSubscription()
                .thenAwait(Duration.ofSeconds(15))
                .expectNext(new ChatEvent.Heartbeat())
                .thenAwait(Duration.ofSeconds(75))
                .thenConsumeWhile(event -> event instanceof ChatEvent.Heartbeat)
                .expectNext(new ChatEvent.Error("INTERNAL_ERROR"))
                .verifyComplete();

        then(limiter).should(times(1)).restore(LIMIT_KEY);
    }

    @Test
    @DisplayName("90초 상한은 요청 시작부터 재서 사전 검사에 80초를 썼으면 10초 뒤 error로 종료함")
    void 전체_상한은_요청_시작부터_잼() {
        model.streaming(Flux.never());
        StepVerifier.withVirtualTime(() -> {
                    service = newService();
                    return service.stream(newChat(), 7L, Duration.ofSeconds(80));
                })
                .expectSubscription()
                .thenAwait(Duration.ofSeconds(10))
                .expectNext(new ChatEvent.Error("INTERNAL_ERROR"))
                .verifyComplete();
    }

    @Test
    @DisplayName("사전 검사가 90초를 다 쓰면 한도 차감과 LLM 호출 없이 error임")
    void 사전_검사가_전체_상한을_다_쓰면_차감과_호출_없이_error임() {
        service = newService();

        List<ChatEvent> events = service.stream(newChat(), 7L, Duration.ofSeconds(90))
                .collectList()
                .block();

        assertThat(events).containsExactly(new ChatEvent.Error("INTERNAL_ERROR"));
        then(limiter).shouldHaveNoInteractions();
        then(classifier).shouldHaveNoInteractions();
        assertThat(model.prompts()).isEmpty();
    }

    private void givenHistory(int count, int length) {
        List<ChatMessageView> messages = IntStream.rangeClosed(1, count)
                .mapToObj(number -> new ChatMessageView(
                        number,
                        number % 2 == 1 ? ChatRole.USER : ChatRole.ASSISTANT,
                        "%02d".formatted(number) + "가".repeat(length),
                        List.of(),
                        List.of(),
                        LocalDateTime.of(2026, 12, 20, 9, 0)))
                .toList();
        given(chatService.find(7L, 3L))
                .willReturn(new ChatDetail(3L, "제목", null, null, LocalDateTime.of(2026, 12, 20, 9, 0), messages));
    }

    private List<String> sentNumbers(ChatClient.Builder builder) {
        model.streaming("답변");
        new ChatStreamService(
                        builder,
                        limiter,
                        classifier,
                        promptFactory,
                        toolsFactory,
                        sourceGenerator,
                        chatService,
                        PROPERTIES,
                        new TransactionTemplate(transactionManager))
                .stream(new ChatMessageRequest(3L, null, "추가 질문", "token"), 7L, Duration.ZERO)
                        .collectList()
                        .block();
        return model.prompts().get(0).getInstructions().stream()
                .filter(message -> message.getMessageType() != MessageType.SYSTEM)
                .map(message -> message.getText().substring(0, 2))
                .toList();
    }

    @Test
    @DisplayName("이어하기는 최근 메시지 10개만 전달함")
    void 이어하기는_최근_메시지_10개만_전달함() {
        givenHistory(12, 1);

        assertThat(sentNumbers(ChatClient.builder(model)))
                .containsExactly("03", "04", "05", "06", "07", "08", "09", "10", "11", "12", "추가");
    }

    @Test
    @DisplayName("추정 입력이 9만 토큰을 넘으면 오래된 기록부터 제외함")
    void 추정_입력이_9만_토큰을_넘으면_오래된_기록부터_제외함() {
        givenHistory(10, 10_000);

        assertThat(sentNumbers(ChatClient.builder(model).defaultAdvisors(new ChatLimitAdvisor())))
                .containsExactly("05", "06", "07", "08", "09", "10", "추가");
    }

    @Test
    @DisplayName("건물 대화는 첫 질문과 후속 질문의 요청에 건물 한 줄이 있고 건물 없는 대화에는 없음")
    void 건물_대화만_첫_질문과_후속_질문의_요청에_건물_한_줄이_있음() {
        BuildingKey key = new BuildingKey("11110", "청운동", "1-1");
        BuildingKey unnamed = new BuildingKey("11110", "청운동", "2-2");
        given(buildingService.find(key))
                .willReturn(new BuildingInfo(key, "가빌", "서울 종로구 청운동 1-1", List.of(), List.of()));
        given(buildingService.find(unnamed))
                .willReturn(new BuildingInfo(unnamed, null, "서울 종로구 청운동 2-2", List.of(), List.of()));
        givenChat(3L, unnamed.id());
        givenChat(4L, null);

        assertThat(systemTexts(buildingService, new ChatMessageRequest(null, key.id(), "첫 질문", "token")))
                .contains("대화 대상 건물: id 11110-청운동-1-1, 이름 가빌, 주소 서울 종로구 청운동 1-1");
        assertThat(systemTexts(buildingService, new ChatMessageRequest(3L, null, "후속 질문", "token")))
                .contains("대화 대상 건물: id 11110-청운동-2-2, 이름 서울 종로구 청운동 2-2, 주소 서울 종로구 청운동 2-2");
        assertThat(systemTexts(buildingService, newChat())).noneMatch(text -> text.startsWith("대화 대상 건물"));
        assertThat(systemTexts(buildingService, new ChatMessageRequest(4L, null, "후속 질문", "token")))
                .noneMatch(text -> text.startsWith("대화 대상 건물"));
    }

    private void givenChat(long chatId, String buildingId) {
        given(chatService.find(7L, chatId))
                .willReturn(new ChatDetail(
                        chatId, "제목", buildingId, null, LocalDateTime.of(2026, 12, 20, 9, 0), List.of()));
    }

    private List<String> systemTexts(BuildingService buildingService, ChatMessageRequest request) {
        StubChatModel buildingModel = new StubChatModel().streaming("답변");
        new ChatStreamService(
                        ChatClient.builder(buildingModel),
                        limiter,
                        classifier,
                        new ChatPromptFactory(lawService, buildingService),
                        toolsFactory,
                        sourceGenerator,
                        chatService,
                        PROPERTIES,
                        new TransactionTemplate(transactionManager))
                .stream(request, 7L, Duration.ZERO).collectList().block();
        return buildingModel.prompts().get(0).getInstructions().stream()
                .filter(message -> message.getMessageType() == MessageType.SYSTEM)
                .map(Message::getText)
                .toList();
    }
}
