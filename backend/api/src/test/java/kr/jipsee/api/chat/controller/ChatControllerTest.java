package kr.jipsee.api.chat.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.BDDMockito.willDoNothing;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;
import kr.jipsee.api.SecuredWebMvcTest;
import kr.jipsee.api.chat.dto.ChatEvent;
import kr.jipsee.api.chat.dto.ChatMessageResponse;
import kr.jipsee.api.chat.service.ChatDailyLimiter;
import kr.jipsee.api.chat.service.ChatRequestGuard;
import kr.jipsee.api.chat.service.ChatStreamService;
import kr.jipsee.chat.dto.ChatDetail;
import kr.jipsee.chat.dto.ChatMessageView;
import kr.jipsee.chat.dto.ChatSource;
import kr.jipsee.chat.dto.ChatSummary;
import kr.jipsee.chat.entity.ChatRole;
import kr.jipsee.chat.service.ChatService;
import kr.jipsee.global.exception.BusinessException;
import kr.jipsee.global.exception.ErrorCode;
import kr.jipsee.user.dto.AuthUser;
import kr.jipsee.user.entity.Provider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import reactor.core.publisher.Flux;

@SecuredWebMvcTest(ChatController.class)
class ChatControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    ChatService chatService;

    @MockitoBean
    ChatDailyLimiter dailyLimiter;

    @MockitoBean
    ChatRequestGuard requestGuard;

    @MockitoBean
    ChatStreamService streamService;

    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.with(authentication(UsernamePasswordAuthenticationToken.authenticated(
                new AuthUser(7L, Provider.GOOGLE), null, List.of()))));
    }

    @Test
    @DisplayName("로그인하지 않으면 401")
    void 로그인하지_않으면_401() throws Exception {
        mockMvc.perform(get("/chats")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/chats/1")).andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/chats/1")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/chats/limit")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("대화 목록은 data.chats에 id, title, 오프셋이 붙은 lastMessageAt을 반환함")
    void 대화_목록은_data_chats에_id_title_오프셋이_붙은_lastMessageAt을_반환함() throws Exception {
        given(chatService.findRecent(7L))
                .willReturn(List.of(new ChatSummary(3L, "전세 질문", LocalDateTime.of(2026, 12, 3, 14, 20))));

        ResultActions result = perform(get("/chats"));

        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.data.chats.length()").value(1))
                .andExpect(jsonPath("$.data.chats[0].id").value(3))
                .andExpect(jsonPath("$.data.chats[0].title").value("전세 질문"))
                .andExpect(jsonPath("$.data.chats[0].lastMessageAt").value("2026-12-03T14:20:00+09:00"));
    }

    @Test
    @DisplayName("대화 조회는 메시지와 건물 이름을 반환하고 건물이 없으면 buildingName이 null임")
    void 대화_조회는_메시지와_건물_이름을_반환하고_건물이_없으면_buildingName이_null임() throws Exception {
        ChatMessageView answer = new ChatMessageView(
                11L,
                ChatRole.ASSISTANT,
                "답변",
                List.of(new ChatSource("출처: 국토교통부 실거래가", "2026년 11월 기준", null)),
                List.of(),
                LocalDateTime.of(2026, 12, 3, 14, 20));
        given(chatService.find(7L, 3L))
                .willReturn(new ChatDetail(
                        3L, "전세 질문", "11110-청운동-1-1", "집씨빌", LocalDateTime.of(2026, 12, 3, 14, 20), List.of(answer)));

        ResultActions result = perform(get("/chats/3"));

        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(3))
                .andExpect(jsonPath("$.data.buildingId").value("11110-청운동-1-1"))
                .andExpect(jsonPath("$.data.buildingName").value("집씨빌"))
                .andExpect(jsonPath("$.data.messages[0].role").value("ASSISTANT"))
                .andExpect(jsonPath("$.data.messages[0].sources[0].label").value("출처: 국토교통부 실거래가"))
                .andExpect(jsonPath("$.data.messages[0].buildings.length()").value(0))
                .andExpect(jsonPath("$.data.messages[0].createdAt").value("2026-12-03T14:20:00+09:00"));
    }

    @Test
    @DisplayName("건물 이름이 없는 대화의 buildingName은 null임")
    void 건물_이름이_없는_대화의_buildingName은_null임() throws Exception {
        given(chatService.find(7L, 3L))
                .willReturn(new ChatDetail(
                        3L, "질문", "11110-청운동-1-1", null, LocalDateTime.of(2026, 12, 3, 14, 20), List.of()));

        ResultActions result = perform(get("/chats/3"));

        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.data.buildingName").doesNotExist());
    }

    @Test
    @DisplayName("남의 대화와 없는 대화의 조회와 삭제는 404 CHAT_NOT_FOUND")
    void 남의_대화와_없는_대화의_조회와_삭제는_404_CHAT_NOT_FOUND() throws Exception {
        given(chatService.find(anyLong(), anyLong())).willThrow(new BusinessException(ErrorCode.CHAT_NOT_FOUND));
        willThrow(new BusinessException(ErrorCode.CHAT_NOT_FOUND))
                .given(chatService)
                .delete(anyLong(), anyLong());

        perform(get("/chats/9"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("CHAT_NOT_FOUND"));
        perform(delete("/chats/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHAT_NOT_FOUND"));
    }

    @Test
    @DisplayName("대화 삭제는 204")
    void 대화_삭제는_204() throws Exception {
        perform(delete("/chats/3")).andExpect(status().isNoContent());

        then(chatService).should().delete(7L, 3L);
    }

    @Test
    @DisplayName("한도 조회는 dailyLimitReached를 반환함")
    void 한도_조회는_dailyLimitReached를_반환함() throws Exception {
        given(dailyLimiter.isReached(7L)).willReturn(true);

        perform(get("/chats/limit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dailyLimitReached").value(true));
    }

    private MockHttpServletRequestBuilder post(String body) {
        return MockMvcRequestBuilders.post("/chats/messages")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }

    @Test
    @DisplayName("비로그인 질문 전송은 401")
    void 비로그인_질문_전송은_401() throws Exception {
        mockMvc.perform(post("{\"content\":\"질문\"}")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("본문이 0자나 1,001자이거나 chatId와 buildingId가 함께 오면 400 VALIDATION_FAILED")
    void 본문이_0자나_1001자이거나_chatId와_buildingId가_함께_오면_400() throws Exception {
        String tooLong = "가".repeat(1001);

        perform(post("{\"content\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        perform(post("{\"content\":\"" + tooLong + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        perform(post("{\"chatId\":3,\"buildingId\":\"11110-청운동-1-1\",\"content\":\"질문\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        then(streamService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("사전 검사 실패는 스트림 시작 전 ProblemDetail이고 일일 한도 초과는 429 CHAT_DAILY_LIMIT")
    void 사전_검사_실패는_ProblemDetail이고_일일_한도_초과는_429() throws Exception {
        willThrow(new BusinessException(ErrorCode.BOT_SUSPECTED))
                .given(requestGuard)
                .check(any(), anyLong());

        perform(post("{\"content\":\"질문\",\"turnstileToken\":\"t\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("BOT_SUSPECTED"));

        willDoNothing().given(requestGuard).check(any(), anyLong());
        given(streamService.stream(any(), anyLong(), any()))
                .willThrow(new BusinessException(ErrorCode.CHAT_DAILY_LIMIT));

        perform(post("{\"content\":\"질문\",\"turnstileToken\":\"t\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("CHAT_DAILY_LIMIT"))
                .andExpect(jsonPath("$.detail").value("오늘 질문 20회를 모두 사용했어요. 내일 다시 이용해 주세요."));
    }

    @Test
    @DisplayName("스트림은 data 한 줄 이벤트와 주석 하트비트를 보내고 SSE 헤더를 설정함")
    void 스트림은_data_한_줄_이벤트와_주석_하트비트를_보내고_SSE_헤더를_설정함() throws Exception {
        ChatMessageResponse message = new ChatMessageResponse(
                11L,
                ChatRole.ASSISTANT,
                "안녕하세요",
                List.of(),
                List.of(),
                OffsetDateTime.parse("2026-12-20T10:00:00+09:00"));
        given(streamService.stream(any(), anyLong(), any()))
                .willReturn(Flux.just(
                        new ChatEvent.Delta("안녕"), new ChatEvent.Heartbeat(), new ChatEvent.Done(message, 3L, "제목")));

        MvcResult started = perform(post("{\"content\":\"질문\",\"turnstileToken\":\"t\"}"))
                .andExpect(request().asyncStarted())
                .andReturn();
        String body = mockMvc.perform(asyncDispatch(started))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-cache, no-transform"))
                .andExpect(header().string("X-Accel-Buffering", "no"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_EVENT_STREAM))
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        assertThat(body).contains("data:{\"type\":\"delta\",\"text\":\"안녕\"}\n\n");
        assertThat(body).contains(":\n\n");
        assertThat(body).contains("data:{\"type\":\"done\",\"message\":{");
        assertThat(body).contains("\"chatId\":3,\"title\":\"제목\"");
        assertThat(body).doesNotContain("event:");
    }

    @Test
    @DisplayName("사전 검사에 걸린 시간을 전체 상한에서 빼도록 스트림에 전달함")
    void 사전_검사에_걸린_시간을_전체_상한에서_빼도록_스트림에_전달함() throws Exception {
        willAnswer(invocation -> {
                    Thread.sleep(100);
                    return null;
                })
                .given(requestGuard)
                .check(any(), anyLong());
        given(streamService.stream(any(), anyLong(), any())).willReturn(Flux.empty());

        perform(post("{\"content\":\"질문\",\"turnstileToken\":\"t\"}"));

        ArgumentCaptor<Duration> elapsed = ArgumentCaptor.forClass(Duration.class);
        then(streamService).should().stream(any(), anyLong(), elapsed.capture());
        assertThat(elapsed.getValue()).isGreaterThanOrEqualTo(Duration.ofMillis(100));
    }
}
