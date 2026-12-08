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

@ActiveProfiles("prod")
@TestPropertySource(properties = {"GOOGLE_CLIENT_ID=prod-client-id", "GOOGLE_CLIENT_SECRET=prod-client-secret"})
class ProdProfileLoginTest extends ServerLoginTestSupport {

    @Test
    @DisplayName("운영 프로필에서 로그인을 시작하면 운영 도메인 콜백 주소로 구글 인증 주소로 이동함")
    void 운영_프로필에서_로그인을_시작하면_운영_도메인_콜백_주소로_구글_인증_주소로_이동함() throws Exception {
        // when
        HttpResponse<Void> result = startLogin("/me");

        // then
        String location = location(result);
        assertThat(result.statusCode()).isEqualTo(302);
        assertThat(location).startsWith("https://accounts.google.com/o/oauth2/v2/auth?");
        assertThat(LoginIntegrationTestSupport.queryParam(location, "scope")).isEqualTo("openid");
        assertThat(LoginIntegrationTestSupport.queryParam(location, "redirect_uri"))
                .isEqualTo("https://jipsee.link/login/oauth2/code/google");
    }

    @Test
    @DisplayName("운영 프로필에서 로그인하면 세션 쿠키가 HttpOnly, Secure, SameSite Lax, 경로 /, 도메인 없음, Max-Age 14일이고 저장소 만료가 14일임")
    void 운영_프로필에서_로그인하면_세션_쿠키가_HttpOnly_Secure_SameSite_Lax_경로_도메인_없음_Max_Age_14일이고_저장소_만료가_14일임() throws Exception {
        // when
        HttpResponse<Void> result = login("/me", "google-sub-prod-cookie");

        // then
        List<String> setCookies = sessionSetCookies(result);
        assertThat(setCookies).hasSize(1);
        assertThat(setCookies.getFirst())
                .contains("HttpOnly")
                .contains("Secure")
                .contains("SameSite=Lax")
                .contains("Path=/;")
                .contains("Max-Age=" + Duration.ofDays(14).toSeconds())
                .doesNotContain("Domain=");
        Long expireSeconds =
                stringRedisTemplate.getExpire(SESSION_KEY_PREFIX + sessionId(sessionCookie(result)), TimeUnit.SECONDS);
        assertThat(expireSeconds)
                .isBetween(
                        Duration.ofDays(14).toSeconds() - 60,
                        Duration.ofDays(14).toSeconds());
    }

    @Test
    @DisplayName("운영 프로필에서 http로 로그아웃하면 204와 Secure 삭제 쿠키 1개를 반환함")
    void 운영_프로필에서_http로_로그아웃하면_204와_Secure_삭제_쿠키_1개를_반환함() throws Exception {
        // when
        HttpResponse<Void> result = post("/logout", null);

        // then
        assertThat(result.statusCode()).isEqualTo(204);
        assertDeleteCookie(sessionSetCookies(result));
        assertThat(sessionSetCookies(result).getFirst()).contains("Secure");
    }
}
