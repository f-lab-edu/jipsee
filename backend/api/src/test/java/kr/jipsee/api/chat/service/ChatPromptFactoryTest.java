package kr.jipsee.api.chat.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import java.util.List;
import kr.jipsee.law.dto.LawTocEntry;
import kr.jipsee.law.service.LawService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ChatPromptFactoryTest {

    @Mock
    LawService lawService;

    @InjectMocks
    ChatPromptFactory factory;

    @Test
    @DisplayName("시스템 프롬프트에 답변 규칙과 법령별 헤더가 있는 전체 조문 목차를 포함함")
    void 시스템_프롬프트에_답변_규칙과_법령별_헤더가_있는_전체_조문_목차를_포함함() {
        given(lawService.findToc())
                .willReturn(List.of(
                        new LawTocEntry("001248", "주택임대차보호법", 3, 0, "대항력 등"),
                        new LawTocEntry("001248", "주택임대차보호법", 6, 3, "계약갱신 요구 등"),
                        new LawTocEntry("002000", "주택임대차보호법 시행령", 10, 0, "보증금 중 일정액의 범위")));

        String prompt = factory.systemPrompt();

        assertThat(prompt).contains("집씨가 수집한 법령 조문에서는 확인되지 않는 내용이에요.");
        assertThat(prompt)
                .contains("# 001248 주택임대차보호법\n3 0 대항력 등\n6 3 계약갱신 요구 등\n")
                .contains("# 002000 주택임대차보호법 시행령\n10 0 보증금 중 일정액의 범위\n");
    }

    @Test
    @DisplayName("조문 목차가 같으면 시스템 프롬프트가 같음")
    void 조문_목차가_같으면_시스템_프롬프트가_같음() {
        given(lawService.findToc()).willReturn(List.of(new LawTocEntry("001248", "주택임대차보호법", 3, 0, "대항력 등")));

        assertThat(factory.systemPrompt()).isEqualTo(factory.systemPrompt());
    }
}
