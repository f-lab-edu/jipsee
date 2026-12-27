package kr.jipsee.api.chat.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.then;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.util.List;
import java.util.UUID;
import kr.jipsee.RedisTestcontainersConfiguration;
import kr.jipsee.TestcontainersConfiguration;
import kr.jipsee.api.chat.client.TurnstileClient;
import kr.jipsee.chat.dto.ChatAnswer;
import kr.jipsee.chat.service.ChatService;
import kr.jipsee.user.dto.AuthUser;
import kr.jipsee.user.entity.Provider;
import kr.jipsee.user.service.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest(properties = "jipsee.chat.enabled=")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({
    TestcontainersConfiguration.class,
    RedisTestcontainersConfiguration.class,
    ChatStreamIntegrationTest.StubModelConfig.class
})
class ChatDisabledIntegrationTest {

    private static final String BODY = "{\"content\":\"전세 질문\",\"turnstileToken\":\"token\"}";

    @MockitoSpyBean
    ChatDailyLimiter limiter;

    @MockitoSpyBean
    TurnstileClient turnstileClient;

    @Autowired
    ChatStreamIntegrationTest.ScriptedModel model;

    @Autowired
    UserService userService;

    @Autowired
    ChatService chatService;

    @Autowired
    MockMvc mockMvc;

    @Test
    @DisplayName("공개 설정이 빈 값이면 로그인 요청은 404이고 LLM 호출, 한도 차감, 저장이 없음")
    void 공개_설정이_빈_값이면_로그인_요청은_404이고_LLM_호출_한도_차감_저장이_없음() throws Exception {
        long userId = userService
                .loginOrSignUp(Provider.GOOGLE, UUID.randomUUID().toString())
                .userId();

        MvcResult result = mockMvc.perform(post("/chats/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY)
                        .with(authentication(UsernamePasswordAuthenticationToken.authenticated(
                                new AuthUser(userId, Provider.GOOGLE), null, List.of()))))
                .andReturn();

        assertThat(result.getResponse().getStatus()).isEqualTo(404);
        assertThat(result.getResponse().getContentAsString()).contains("PATH_NOT_FOUND");
        assertThat(model.prompts()).isEmpty();
        then(turnstileClient).shouldHaveNoInteractions();
        then(limiter).shouldHaveNoInteractions();
        assertThat(chatService.findRecent(userId)).isEmpty();
    }

    @Test
    @DisplayName("공개 설정이 꺼져 있어도 비로그인 요청은 401")
    void 공개_설정이_꺼져_있어도_비로그인_요청은_401() throws Exception {
        MvcResult result = mockMvc.perform(post("/chats/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andReturn();

        assertThat(result.getResponse().getStatus()).isEqualTo(401);
    }

    @Test
    @DisplayName("공개 설정이 꺼져 있어도 대화 목록, 상세, 한도 조회와 삭제는 동작함")
    void 공개_설정이_꺼져_있어도_대화_목록_상세_한도_조회와_삭제는_동작함() throws Exception {
        long userId = userService
                .loginOrSignUp(Provider.GOOGLE, UUID.randomUUID().toString())
                .userId();
        long chatId = chatService
                .save(userId, null, null, "저장된 질문", new ChatAnswer("답", List.of(), List.of(), "m", 1, 1, 0, 0, null))
                .chatId();

        MvcResult list = perform(get("/chats"), userId);
        MvcResult detail = perform(get("/chats/{id}", chatId), userId);
        MvcResult limit = perform(get("/chats/limit"), userId);
        MvcResult deleted = perform(delete("/chats/{id}", chatId), userId);

        assertThat(list.getResponse().getStatus()).isEqualTo(200);
        assertThat(list.getResponse().getContentAsString()).contains("저장된 질문");
        assertThat(detail.getResponse().getStatus()).isEqualTo(200);
        assertThat(detail.getResponse().getContentAsString()).contains("저장된 질문");
        assertThat(limit.getResponse().getStatus()).isEqualTo(200);
        assertThat(limit.getResponse().getContentAsString()).contains("\"dailyLimitReached\":false");
        assertThat(deleted.getResponse().getStatus()).isEqualTo(204);
        assertThat(chatService.findRecent(userId)).isEmpty();
    }

    private MvcResult perform(MockHttpServletRequestBuilder request, long userId) throws Exception {
        return mockMvc.perform(request.with(authentication(UsernamePasswordAuthenticationToken.authenticated(
                        new AuthUser(userId, Provider.GOOGLE), null, List.of()))))
                .andReturn();
    }
}
