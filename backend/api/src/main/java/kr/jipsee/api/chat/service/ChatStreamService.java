package kr.jipsee.api.chat.service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import kr.jipsee.api.chat.config.ChatProperties;
import kr.jipsee.api.chat.dto.ChatEvent;
import kr.jipsee.api.chat.dto.ChatMessageRequest;
import kr.jipsee.api.chat.dto.ChatMessageResponse;
import kr.jipsee.chat.dto.ChatAnswer;
import kr.jipsee.chat.dto.ChatDetail;
import kr.jipsee.chat.dto.ChatMessageView;
import kr.jipsee.chat.dto.ChatSources;
import kr.jipsee.chat.dto.SavedChat;
import kr.jipsee.chat.entity.ChatRole;
import kr.jipsee.chat.service.ChatService;
import kr.jipsee.chat.service.ChatSourceGenerator;
import kr.jipsee.global.exception.BusinessException;
import kr.jipsee.global.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@Slf4j
@Service
public class ChatStreamService {

    static final Duration HEARTBEAT_INTERVAL = Duration.ofSeconds(15);
    static final Duration TOTAL_TIMEOUT = Duration.ofSeconds(90);

    private static final int HISTORY_LIMIT = 10;

    private final ChatClient chatClient;
    private final ChatDailyLimiter dailyLimiter;
    private final TopicClassifier topicClassifier;
    private final ChatPromptFactory promptFactory;
    private final ChatToolsFactory toolsFactory;
    private final ChatSourceGenerator sourceGenerator;
    private final ChatService chatService;
    private final ChatProperties properties;
    private final TransactionTemplate transactionTemplate;

    public ChatStreamService(
            ChatClient.Builder chatClientBuilder,
            ChatDailyLimiter dailyLimiter,
            TopicClassifier topicClassifier,
            ChatPromptFactory promptFactory,
            ChatToolsFactory toolsFactory,
            ChatSourceGenerator sourceGenerator,
            ChatService chatService,
            ChatProperties properties,
            TransactionTemplate transactionTemplate) {
        this.chatClient = chatClientBuilder.build();
        this.dailyLimiter = dailyLimiter;
        this.topicClassifier = topicClassifier;
        this.promptFactory = promptFactory;
        this.toolsFactory = toolsFactory;
        this.sourceGenerator = sourceGenerator;
        this.chatService = chatService;
        this.properties = properties;
        this.transactionTemplate = transactionTemplate;
    }

    public Flux<ChatEvent> stream(ChatMessageRequest request, long userId, Duration elapsed) {
        String key =
                dailyLimiter.tryConsume(userId).orElseThrow(() -> new BusinessException(ErrorCode.CHAT_DAILY_LIMIT));
        RequestState state = new RequestState(key);
        ChatUsage usage = new ChatUsage();

        Flux<ChatEvent> core = Mono.fromCallable(() -> prepare(request, userId, usage))
                .subscribeOn(Schedulers.boundedElastic())
                .flatMapMany(prepared -> answer(request, userId, prepared, usage, state))
                .concatMap(state::probeBeforeFirstDelta)
                .doOnNext(state::observe)
                .mergeWith(deadline(TOTAL_TIMEOUT.minus(elapsed), state))
                .onErrorResume(error -> {
                    log.error("챗봇 스트림 처리 실패", error);
                    state.fail();
                    return Flux.just(ChatEvent.Error.internal());
                })
                .doOnCancel(state::cancel);

        return Flux.merge(core, Flux.interval(HEARTBEAT_INTERVAL).<ChatEvent>map(tick -> new ChatEvent.Heartbeat()))
                .takeUntil(event -> event instanceof ChatEvent.Done || event instanceof ChatEvent.Error)
                .doOnNext(state::emit)
                .doOnRequest(requested -> state.confirmDelivery());
    }

    private Prepared prepare(ChatMessageRequest request, long userId, ChatUsage usage) {
        ChatDetail chat = request.chatId() == null ? null : chatService.find(userId, request.chatId());
        List<ChatMessageView> history = chat == null ? List.of() : chat.messages();
        String buildingId = chat == null ? request.buildingId() : chat.buildingId();
        List<String> recent = history.stream().map(ChatMessageView::content).toList();
        TopicClass topic = topicClassifier.classify(request.content(), recent, usage);
        if (topic.fixedAnswer().isPresent()) {
            return new Prepared(topic, null, List.of());
        }
        List<Message> messages = new ArrayList<>();
        promptFactory.buildingLine(buildingId).map(SystemMessage::new).ifPresent(messages::add);
        messages.addAll(toMessages(history));
        return new Prepared(topic, promptFactory.systemPrompt(), messages);
    }

    private Flux<ChatEvent> answer(
            ChatMessageRequest request, long userId, Prepared prepared, ChatUsage usage, RequestState state) {
        if (prepared.topic().fixedAnswer().isPresent()) {
            String text = prepared.topic().fixedAnswer().get();
            return Flux.concat(
                    Mono.just(new ChatEvent.Delta(text)),
                    saveAndDone(request, userId, text, new ChatSources(List.of(), List.of()), usage, state));
        }
        ChatTools tools = toolsFactory.create();
        StringBuffer answer = new StringBuffer();
        Flux<ChatEvent> deltas = chatClient
                .prompt()
                .system(prepared.systemPrompt())
                .messages(prepared.messages())
                .user(request.content())
                .tools(tools)
                .advisors(advisors -> advisors.param(UsageRecordingAdvisor.USAGE_KEY, usage))
                .stream()
                .chatResponse()
                .mapNotNull(ChatStreamService::text)
                .doOnNext(answer::append)
                .map(ChatEvent.Delta::new);
        return Flux.concat(deltas, Mono.defer(() -> {
            String text = answer.toString();
            return saveAndDone(request, userId, text, sourceGenerator.generate(tools.records(), text), usage, state);
        }));
    }

    private Mono<ChatEvent> saveAndDone(
            ChatMessageRequest request,
            long userId,
            String text,
            ChatSources sources,
            ChatUsage usage,
            RequestState state) {
        return Mono.fromCallable(() -> {
                    ChatAnswer chatAnswer = new ChatAnswer(
                            text,
                            sources.sources(),
                            sources.buildings(),
                            properties.model(),
                            usage.inputTokens(),
                            usage.outputTokens(),
                            usage.cacheReadTokens(),
                            usage.cacheWriteTokens(),
                            usage.cost());
                    SavedChat saved = transactionTemplate.execute(status -> {
                        SavedChat result = chatService.save(
                                userId, request.chatId(), request.buildingId(), request.content(), chatAnswer);
                        if (state.claimCommit()) {
                            return result;
                        }
                        status.setRollbackOnly();
                        return null;
                    });
                    if (saved == null) {
                        return null;
                    }
                    return (ChatEvent) new ChatEvent.Done(
                            ChatMessageResponse.from(saved.message()),
                            saved.created() ? saved.chatId() : null,
                            saved.created() ? saved.title() : null);
                })
                .subscribeOn(Schedulers.boundedElastic());
    }

    private static Mono<ChatEvent> deadline(Duration remaining, RequestState state) {
        return Mono.delay(remaining.isNegative() ? Duration.ZERO : remaining)
                .filter(tick -> state.abort())
                .flatMap(tick -> Mono.<ChatEvent>error(new TimeoutException("챗봇 응답 전체 상한 초과")));
    }

    private static List<Message> toMessages(List<ChatMessageView> history) {
        return history.stream()
                .skip(Math.max(0, history.size() - HISTORY_LIMIT))
                .map(message -> message.role() == ChatRole.USER
                        ? (Message) new UserMessage(message.content())
                        : new AssistantMessage(message.content()))
                .toList();
    }

    private static String text(ChatResponse response) {
        if (response.getResult() == null || response.getResult().getOutput() == null) {
            return null;
        }
        String text = response.getResult().getOutput().getText();
        return text == null || text.isEmpty() ? null : text;
    }

    private record Prepared(TopicClass topic, String systemPrompt, List<Message> messages) {}

    private enum Outcome {
        RUNNING,
        COMMITTED,
        ABORTED
    }

    private final class RequestState {

        private final String limitKey;
        private final AtomicReference<Outcome> outcome = new AtomicReference<>(Outcome.RUNNING);
        private final AtomicReference<ChatEvent> lastEmitted = new AtomicReference<>();
        private final AtomicBoolean probed = new AtomicBoolean();
        private final AtomicBoolean firstDeltaGenerated = new AtomicBoolean();
        private final AtomicBoolean firstDeltaDelivered = new AtomicBoolean();
        private final AtomicBoolean restored = new AtomicBoolean();

        RequestState(String limitKey) {
            this.limitKey = limitKey;
        }

        Flux<ChatEvent> probeBeforeFirstDelta(ChatEvent event) {
            if (event instanceof ChatEvent.Delta && probed.compareAndSet(false, true)) {
                return Flux.just(new ChatEvent.Heartbeat(), event);
            }
            return Flux.just(event);
        }

        void observe(ChatEvent event) {
            if (event instanceof ChatEvent.Delta) {
                firstDeltaGenerated.set(true);
            }
        }

        void emit(ChatEvent event) {
            lastEmitted.set(event);
        }

        void confirmDelivery() {
            if (lastEmitted.get() instanceof ChatEvent.Delta) {
                firstDeltaDelivered.set(true);
            }
        }

        boolean claimCommit() {
            return outcome.compareAndSet(Outcome.RUNNING, Outcome.COMMITTED);
        }

        boolean abort() {
            return outcome.compareAndSet(Outcome.RUNNING, Outcome.ABORTED);
        }

        void fail() {
            abort();
            if (!firstDeltaGenerated.get()) {
                restore();
            }
        }

        void cancel() {
            if (abort() && !firstDeltaDelivered.get()) {
                restore();
            }
        }

        private void restore() {
            if (restored.compareAndSet(false, true)) {
                try {
                    dailyLimiter.restore(limitKey);
                } catch (RuntimeException exception) {
                    log.error("일일 한도 복구 실패", exception);
                }
            }
        }
    }
}
