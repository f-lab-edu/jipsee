package kr.jipsee.api.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.client.ExchangeResult;

@ActiveProfiles("local")
@TestPropertySource(properties = {"GOOGLE_CLIENT_ID=local-client-id", "GOOGLE_CLIENT_SECRET=local-client-secret"})
class LocalProfileLoginTest extends ServerLoginTestSupport {

    @Nested
    @DisplayName("로그인 시작")
    class Start {

        @Test
        @DisplayName("로컬 프로필에서 로그인을 시작하면 scope openid와 로컬 콜백 주소로 구글 인증 주소로 이동함")
        void 로컬_프로필에서_로그인을_시작하면_scope_openid와_로컬_콜백_주소로_구글_인증_주소로_이동함() {
            // when
            ExchangeResult result = startLogin("/me");

            // then
            String location = location(result);
            assertThat(result.getStatus().value()).isEqualTo(302);
            assertThat(location).startsWith("https://accounts.google.com/o/oauth2/v2/auth?");
            assertThat(LoginIntegrationTestSupport.queryParam(location, "scope"))
                    .isEqualTo("openid");
            assertThat(LoginIntegrationTestSupport.queryParam(location, "redirect_uri"))
                    .isEqualTo("http://localhost:3000/login/oauth2/code/google");
        }
    }

    @Nested
    @DisplayName("로그인 성공")
    class Success {

        @Test
        @DisplayName("로컬 프로필에서 로그인하면 세션 쿠키에 Secure가 없고 나머지 속성은 운영과 같음")
        void 로컬_프로필에서_로그인하면_세션_쿠키에_Secure가_없고_나머지_속성은_운영과_같음() {
            // when
            ExchangeResult result = login("/me", "google-sub-local-cookie");

            // then
            List<String> setCookies = sessionSetCookies(result);
            assertThat(setCookies).hasSize(1);
            assertThat(setCookies.getFirst())
                    .contains("HttpOnly")
                    .contains("SameSite=Lax")
                    .contains("Path=/;")
                    .contains("Max-Age=" + Duration.ofDays(14).toSeconds())
                    .doesNotContain("Secure")
                    .doesNotContain("Domain=");
            Long expireSeconds = stringRedisTemplate.getExpire(
                    SESSION_KEY_PREFIX + sessionId(sessionCookie(result)), TimeUnit.SECONDS);
            assertThat(expireSeconds)
                    .isBetween(
                            Duration.ofDays(14).toSeconds() - 60,
                            Duration.ofDays(14).toSeconds());
        }

        @Test
        @DisplayName("next에 ASCII가 아닌 문자가 있으면 percent-encoding한 Location으로 원래 화면에 이동함")
        void next에_ASCII가_아닌_문자가_있으면_percent_encoding한_Location으로_원래_화면에_이동함() {
            // when
            ExchangeResult result = login("/search?keyword=역삼", "google-sub-non-ascii-next");

            // then
            assertThat(result.getStatus().value()).isEqualTo(302);
            String location = result.getResponseHeaders().getFirst("Location");
            assertThat(location).isNotNull();
            assertThat(URLDecoder.decode(location, StandardCharsets.UTF_8)).isEqualTo("/search?keyword=역삼");
        }
    }
}
