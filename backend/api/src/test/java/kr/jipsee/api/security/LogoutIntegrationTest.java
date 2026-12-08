package kr.jipsee.api.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LogoutIntegrationTest extends ServerLoginTestSupport {

    @Test
    @DisplayName("로그인 세션으로 CSRF 토큰 없이 로그아웃하면 204와 삭제 쿠키 1개를 반환하고 같은 쿠키는 인증되지 않음")
    void 로그인_세션으로_CSRF_토큰_없이_로그아웃하면_204와_삭제_쿠키_1개를_반환하고_같은_쿠키는_인증되지_않음() throws Exception {
        // given
        String cookie = sessionCookie(login("/me", "google-sub-logout"));

        // when
        HttpResponse<Void> result = post("/logout", cookie);

        // then
        assertThat(result.statusCode()).isEqualTo(204);
        assertDeleteCookie(sessionSetCookies(result));
        assertThat(sessionSetCookies(result).getFirst()).doesNotContain("Secure");
        assertThat(get("/users/me", cookie).statusCode()).isEqualTo(401);
    }

    @Test
    @DisplayName("세션 없이 로그아웃하면 204와 삭제 쿠키 1개를 반환함")
    void 세션_없이_로그아웃하면_204와_삭제_쿠키_1개를_반환함() throws Exception {
        // when
        HttpResponse<Void> result = post("/logout", null);

        // then
        assertThat(result.statusCode()).isEqualTo(204);
        assertDeleteCookie(sessionSetCookies(result));
    }
}
