package kr.jipsee.api.chat.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.openai.core.JsonValue;
import com.openai.models.completions.CompletionUsage;
import java.math.BigDecimal;
import java.util.List;
import kr.jipsee.api.chat.llm.StubChatModel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

class UsageRecordingAdvisorTest {

    private static CompletionUsage nativeUsage(long prompt, long completion, Long cacheWrite, String cost) {
        CompletionUsage.Builder builder = CompletionUsage.builder()
                .promptTokens(prompt)
                .completionTokens(completion)
                .totalTokens(prompt + completion);
        if (cacheWrite != null) {
            builder.promptTokensDetails(CompletionUsage.PromptTokensDetails.builder()
                    .cachedTokens(0)
                    .cacheWriteTokens(cacheWrite)
                    .build());
        }
        if (cost != null) {
            builder.putAdditionalProperty("cost", JsonValue.from(new BigDecimal(cost)));
        }
        return builder.build();
    }

    private static ChatResponse response(long prompt, long completion, long cacheRead, CompletionUsage nativeUsage) {
        return new ChatResponse(
                List.of(new Generation(new AssistantMessage("답"))),
                ChatResponseMetadata.builder()
                        .usage(new DefaultUsage(
                                (int) prompt,
                                (int) completion,
                                (int) (prompt + completion),
                                nativeUsage,
                                cacheRead,
                                null))
                        .build());
    }

    private static final class SequenceModel extends StubChatModel {

        private final List<ChatResponse> responses;
        private int index;

        SequenceModel(List<ChatResponse> responses) {
            this.responses = responses;
        }

        @Override
        public ChatResponse call(Prompt prompt) {
            return responses.get(index++);
        }
    }

    private static void callTwice(ChatClient client, ChatUsage usage) {
        for (String question : List.of("분류", "본 호출")) {
            client.prompt()
                    .user(question)
                    .advisors(advisors -> advisors.param(UsageRecordingAdvisor.USAGE_KEY, usage))
                    .call()
                    .content();
        }
    }

    @Test
    @DisplayName("분류 호출과 본 호출의 입력, 출력, 캐시 읽기, 캐시 쓰기 토큰과 cost를 합산함")
    void 분류_호출과_본_호출의_사용량을_합산함() {
        SequenceModel model = new SequenceModel(List.of(
                response(100, 5, 0, nativeUsage(100, 5, 0L, "0.0001")),
                response(2000, 300, 1500, nativeUsage(2000, 300, 40L, "0.0023"))));
        ChatClient client = ChatClient.builder(model)
                .defaultAdvisors(new UsageRecordingAdvisor())
                .build();
        ChatUsage usage = new ChatUsage();

        callTwice(client, usage);

        assertThat(usage.inputTokens()).isEqualTo(2100);
        assertThat(usage.outputTokens()).isEqualTo(305);
        assertThat(usage.cacheReadTokens()).isEqualTo(1500);
        assertThat(usage.cacheWriteTokens()).isEqualTo(40);
        assertThat(usage.cost()).isEqualByComparingTo("0.0024");
    }

    @Test
    @DisplayName("한 회차라도 캐시 쓰기 토큰이나 cost를 읽지 못하면 두 값은 null이고 나머지는 합산함")
    void 한_회차라도_캐시_쓰기_토큰이나_cost를_읽지_못하면_두_값은_null임() {
        SequenceModel model = new SequenceModel(List.of(
                response(100, 5, 0, nativeUsage(100, 5, 0L, "0.0001")),
                response(2000, 300, 1500, nativeUsage(2000, 300, null, null))));
        ChatClient client = ChatClient.builder(model)
                .defaultAdvisors(new UsageRecordingAdvisor())
                .build();
        ChatUsage usage = new ChatUsage();

        callTwice(client, usage);

        assertThat(usage.inputTokens()).isEqualTo(2100);
        assertThat(usage.cacheWriteTokens()).isNull();
        assertThat(usage.cost()).isNull();
    }

    @Test
    @DisplayName("한 회차라도 사용량이 없으면 합계와 cost가 모두 null임")
    void 한_회차라도_사용량이_없으면_모든_값이_null임() {
        SequenceModel model = new SequenceModel(List.of(
                response(100, 5, 0, nativeUsage(100, 5, 0L, "0.0001")),
                new ChatResponse(List.of(new Generation(new AssistantMessage("답"))))));
        ChatClient client = ChatClient.builder(model)
                .defaultAdvisors(new UsageRecordingAdvisor())
                .build();
        ChatUsage usage = new ChatUsage();

        callTwice(client, usage);

        assertThat(usage.inputTokens()).isNull();
        assertThat(usage.outputTokens()).isNull();
        assertThat(usage.cacheReadTokens()).isNull();
        assertThat(usage.cacheWriteTokens()).isNull();
        assertThat(usage.cost()).isNull();
    }

    @Test
    @DisplayName("어드바이저가 한 번도 사용량을 기록하지 못하면 모든 값이 null임")
    void 어드바이저가_한_번도_사용량을_기록하지_못하면_모든_값이_null임() {
        ChatUsage usage = new ChatUsage();

        assertThat(usage.inputTokens()).isNull();
        assertThat(usage.cacheWriteTokens()).isNull();
        assertThat(usage.cost()).isNull();
    }
}
