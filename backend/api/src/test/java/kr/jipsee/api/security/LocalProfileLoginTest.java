package kr.jipsee.api.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

@ActiveProfiles("local")
@TestPropertySource(properties = {"GOOGLE_CLIENT_ID=local-client-id", "GOOGLE_CLIENT_SECRET=local-client-secret"})
class LocalProfileLoginTest extends ServerLoginTestSupport {

    @Test
    @DisplayName("로컬 프로필에서 로그인을 시작하면 scope openid와 로컬 콜백 주소로 구글 인증 주소로 이동함")
    void 로컬_프로필에서_로그인을_시작하면_scope_openid와_로컬_콜백_주소로_구글_인증_주소로_이동함() throws Exception {
        // when
        HttpResponse<Void> result = startLogin("/me");

        // then
        String location = location(result);
        assertThat(result.statusCode()).isEqualTo(302);
        assertThat(location).startsWith("https://accounts.google.com/o/oauth2/v2/auth?");
        assertThat(LoginIntegrationTestSupport.queryParam(location, "scope")).isEqualTo("openid");
        assertThat(LoginIntegrationTestSupport.queryParam(location, "redirect_uri"))
                .isEqualTo("http://localhost:3000/login/oauth2/code/google");
    }

    @Test
    @DisplayName("로컬 프로필에서 로그인하면 세션 쿠키에 Secure가 없고 나머지 속성은 운영과 같음")
    void 로컬_프로필에서_로그인하면_세션_쿠키에_Secure가_없고_나머지_속성은_운영과_같음() throws Exception {
        // when
        HttpResponse<Void> result = login("/me", "google-sub-local-cookie");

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
        Long expireSeconds =
                stringRedisTemplate.getExpire(SESSION_KEY_PREFIX + sessionId(sessionCookie(result)), TimeUnit.SECONDS);
        assertThat(expireSeconds)
                .isBetween(
                        Duration.ofDays(14).toSeconds() - 60,
                        Duration.ofDays(14).toSeconds());
    }
}
