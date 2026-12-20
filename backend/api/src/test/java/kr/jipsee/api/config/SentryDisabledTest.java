package kr.jipsee.api.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.sentry.spring.boot4.SentryAutoConfiguration;
import io.sentry.spring.boot4.SentryLogbackAppenderAutoConfiguration;
import java.util.List;
import kr.jipsee.api.SecuredWebMvcTest;
import kr.jipsee.user.dto.AuthUser;
import kr.jipsee.user.entity.Provider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SecuredWebMvcTest(SentryTestConfiguration.ThrowingController.class)
@Import({SentryTestConfiguration.class, SentryTestConfiguration.ThrowingController.class})
@ImportAutoConfiguration({SentryAutoConfiguration.class, SentryLogbackAppenderAutoConfiguration.class})
@TestPropertySource(properties = "sentry.dsn=")
class SentryDisabledTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    RecordingTransportFactory transport;

    @Test
    @DisplayName("DSN이 없거나 빈 값이면 정상 시작하고 처리하지 않은 예외가 발생해도 이벤트가 전송되지 않는다")
    void startsWithoutDsnAndSendsNothing() throws Exception {
        mockMvc.perform(get("/test/sentry/throw").with(authentication(loggedIn())))
                .andExpect(status().isInternalServerError());

        assertThat(transport.events()).isEmpty();
        assertThat(transport.createdCount()).isZero();
    }

    private static UsernamePasswordAuthenticationToken loggedIn() {
        return new UsernamePasswordAuthenticationToken(new AuthUser(1L, Provider.GOOGLE), null, List.of());
    }
}
