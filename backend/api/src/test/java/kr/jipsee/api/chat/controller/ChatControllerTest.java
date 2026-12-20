package kr.jipsee.api.chat.controller;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import kr.jipsee.api.SecuredWebMvcTest;
import kr.jipsee.api.chat.service.ChatDailyLimiter;
import kr.jipsee.chat.dto.ChatDetail;
import kr.jipsee.chat.dto.ChatMessageView;
import kr.jipsee.chat.dto.ChatSource;
import kr.jipsee.chat.dto.ChatSummary;
import kr.jipsee.chat.entity.ChatRole;
import kr.jipsee.chat.service.ChatService;
import kr.jipsee.deal.dto.BuildingInfo;
import kr.jipsee.deal.service.BuildingService;
import kr.jipsee.global.exception.BusinessException;
import kr.jipsee.global.exception.ErrorCode;
import kr.jipsee.user.dto.AuthUser;
import kr.jipsee.user.entity.Provider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SecuredWebMvcTest(ChatController.class)
class ChatControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    ChatService chatService;

    @MockitoBean
    BuildingService buildingService;

    @MockitoBean
    ChatDailyLimiter dailyLimiter;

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
                        3L, "전세 질문", "11110-청운동-1-1", LocalDateTime.of(2026, 12, 3, 14, 20), List.of(answer)));
        given(buildingService.find(Mockito.any()))
                .willReturn(new BuildingInfo(null, "집씨빌", "서울 종로구 청운동 1-1", List.of(), List.of()));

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
    @DisplayName("건물이 사라졌으면 buildingName이 null임")
    void 건물이_사라졌으면_buildingName이_null임() throws Exception {
        given(chatService.find(7L, 3L))
                .willReturn(
                        new ChatDetail(3L, "질문", "11110-청운동-1-1", LocalDateTime.of(2026, 12, 3, 14, 20), List.of()));
        given(buildingService.find(Mockito.any())).willThrow(new BusinessException(ErrorCode.BUILDING_NOT_FOUND));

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

        Mockito.verify(chatService).delete(7L, 3L);
    }

    @Test
    @DisplayName("한도 조회는 dailyLimitReached를 반환함")
    void 한도_조회는_dailyLimitReached를_반환함() throws Exception {
        given(dailyLimiter.isReached(7L)).willReturn(true);

        perform(get("/chats/limit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dailyLimitReached").value(true));
    }
}
