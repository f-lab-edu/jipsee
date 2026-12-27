package kr.jipsee.api.chat.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import kr.jipsee.api.chat.config.ChatProperties;
import kr.jipsee.api.chat.llm.StubChatModel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.Prompt;

class TopicClassifierTest {

    private static final ChatProperties PROPERTIES = new ChatProperties("anthropic/claude-haiku-5.5", true);

    private final StubChatModel model = new StubChatModel();

    private TopicClass classify(String answer) {
        model.answering(answer);
        return new TopicClassifier(ChatClient.builder(model), PROPERTIES).classify("질문", List.of());
    }

    @Test
    @DisplayName("본 호출 대상 두 분류는 고정 문구가 없고 나머지 세 분류는 정해진 고정 문구를 가짐")
    void 본_호출_대상_두_분류는_고정_문구가_없고_나머지_세_분류는_정해진_고정_문구를_가짐() {
        assertThat(classify("IN_SCOPE").fixedAnswer()).isEmpty();
        assertThat(classify("INDIVIDUAL_CASE").fixedAnswer()).isEmpty();
        assertThat(classify("JUDGMENT").fixedAnswer()).contains("계약 여부는 판단하지 않아요. 건물 정보, 거래 기록은 안내해요.");
        assertThat(classify("OUT_OF_SCOPE").fixedAnswer()).contains("집씨 챗봇은 부동산 거래와 임대차 관련 질문에만 답할 수 있어요.");
        assertThat(classify("INJECTION").fixedAnswer()).contains("처리할 수 없는 요청이에요.");
    }

    @Test
    @DisplayName("분류 응답을 해석할 수 없으면 분류 없이 넘기지 않고 오류가 됨")
    void 분류_응답을_해석할_수_없으면_분류_없이_넘기지_않고_오류가_됨() {
        assertThatThrownBy(() -> classify("모르겠어요")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> classify("")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("대소문자와 앞뒤의 문장 부호, 백틱이 달라도 분류로 해석함")
    void 대소문자와_앞뒤의_문장_부호_백틱이_달라도_분류로_해석함() {
        assertThat(classify("in_scope.").fixedAnswer()).isEmpty();
        assertThat(classify("`JUDGMENT`").fixedAnswer()).contains("계약 여부는 판단하지 않아요. 건물 정보, 거래 기록은 안내해요.");
        assertThat(classify("**Injection**\n").fixedAnswer()).contains("처리할 수 없는 요청이에요.");
        assertThatThrownBy(() -> classify("IN_SCOPE 입니다")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("분류 입력에는 규칙, 질문, 직전 메시지 2개만 들어감")
    void 분류_입력에는_규칙_질문_직전_메시지_2개만_들어감() {
        model.answering("IN_SCOPE");

        new TopicClassifier(ChatClient.builder(model), PROPERTIES)
                .classify("그럼 갱신은요?", List.of("가장 오래된 메시지", "전세 계약 질문", "답변입니다"));

        Prompt prompt = model.prompts().get(0);
        assertThat(prompt.getContents())
                .contains("그럼 갱신은요?", "전세 계약 질문", "답변입니다")
                .doesNotContain("가장 오래된 메시지");
        assertThat(prompt.getInstructions()).hasSize(2);
    }
}
