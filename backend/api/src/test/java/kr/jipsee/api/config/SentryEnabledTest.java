package kr.jipsee.api.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.sentry.SentryEvent;
import io.sentry.protocol.User;
import io.sentry.spring.boot4.SentryAutoConfiguration;
import io.sentry.spring.boot4.SentryLogbackAppenderAutoConfiguration;
import java.util.List;
import kr.jipsee.api.SecuredWebMvcTest;
import kr.jipsee.user.dto.AuthUser;
import kr.jipsee.user.entity.Provider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SecuredWebMvcTest(SentryTestConfiguration.ThrowingController.class)
@Import({SentryTestConfiguration.class, SentryTestConfiguration.ThrowingController.class})
@ImportAutoConfiguration({SentryAutoConfiguration.class, SentryLogbackAppenderAutoConfiguration.class})
@TestPropertySource(
        properties = {
            "sentry.dsn=https://public@localhost/1",
            "sentry.environment=production",
            "sentry.release=release-1"
        })
class SentryEnabledTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    RecordingTransportFactory transport;

    @BeforeEach
    void clearRecorded() {
        transport.reset();
    }

    @Test
    @DisplayName("처리하지 않은 예외마다 오류 이벤트 1건이 설정한 environment와 release로 전송되고 정상 요청에는 추적 이벤트가 없다")
    void sendsOneErrorEventPerException() throws Exception {
        mockMvc.perform(get("/test/sentry/throw").with(authentication(loggedIn())));
        mockMvc.perform(get("/test/sentry/throw").with(authentication(loggedIn())));
        mockMvc.perform(get("/test/sentry/ok").with(authentication(loggedIn())));

        List<SentryEvent> events = transport.events();
        assertThat(events).hasSize(2);
        assertThat(events).allSatisfy(event -> {
            assertThat(event.getEnvironment()).isEqualTo("production");
            assertThat(event.getRelease()).isEqualTo("release-1");
        });
        assertThat(transport.transactionCount()).isZero();
    }

    @Test
    @DisplayName("업무 예외로 4xx를 응답하는 요청은 이벤트가 전송되지 않는다")
    void sendsNothingForBusinessException() throws Exception {
        mockMvc.perform(get("/test/sentry/business").with(authentication(loggedIn())))
                .andExpect(status().isNotFound());

        assertThat(transport.events()).isEmpty();
    }

    @Test
    @DisplayName("로그인한 사용자의 요청 본문이 있는 요청에서 예외가 발생해도 이벤트에 요청 본문과 사용자 정보가 없다")
    void omitsRequestBodyAndUser() throws Exception {
        mockMvc.perform(post("/test/sentry/throw")
                .with(authentication(loggedIn()))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\"이 건물 전세가율이 궁금해요\"}"));

        assertThat(transport.events()).hasSize(1);
        SentryEvent event = transport.events().get(0);
        assertThat(hasUserInfo(event.getUser())).isFalse();
        assertThat(event.getRequest() == null || event.getRequest().getData() == null)
                .isTrue();
    }

    private static UsernamePasswordAuthenticationToken loggedIn() {
        return new UsernamePasswordAuthenticationToken(new AuthUser(1L, Provider.GOOGLE), null, List.of());
    }

    private static boolean hasUserInfo(User user) {
        return user != null
                && (user.getId() != null
                        || user.getIpAddress() != null
                        || user.getUsername() != null
                        || user.getEmail() != null
                        || user.getData() != null);
    }
}
