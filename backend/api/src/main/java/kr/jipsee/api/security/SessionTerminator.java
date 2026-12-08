package kr.jipsee.api.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.session.web.http.CookieSerializer;
import org.springframework.session.web.http.CookieSerializer.CookieValue;
import org.springframework.stereotype.Component;

/**
 * 세션 삭제와 삭제 쿠키 작성
 *
 * - 세션 있음: 무효화만 하고 Spring Session이 쓰는 삭제 쿠키 사용
 * - 세션 없음: 발급 때와 같은 CookieSerializer로 삭제 쿠키 작성
 */
@Component
@RequiredArgsConstructor
public class SessionTerminator implements LogoutHandler {

    private final CookieSerializer cookieSerializer;

    @Override
    public void logout(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        terminate(request, response);
    }

    public void terminate(HttpServletRequest request, HttpServletResponse response) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
            return;
        }
        cookieSerializer.writeCookieValue(new CookieValue(request, response, ""));
    }
}
