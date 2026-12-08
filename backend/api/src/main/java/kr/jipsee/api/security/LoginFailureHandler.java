package kr.jipsee.api.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

/**
 * 로그인 실패 처리. /login?error로 이동하고 loginNext가 있으면 next로 전달
 *
 * - 로그에는 예외 클래스와 사유 코드만 기록. 예외 메시지에 구글 사용자 식별자가 들어갈 수 있어 기록하지 않음
 */
@Component
@Slf4j
public class LoginFailureHandler implements AuthenticationFailureHandler {

    private static final String FAILURE_LOCATION = "/login?error";

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
            throws IOException {
        log.warn(
                "로그인 실패 reason={} exception={}",
                toReason(exception),
                NestedExceptionUtils.getMostSpecificCause(exception).getClass().getName());

        String next = readLoginNext(request);
        if (next == null) {
            response.sendRedirect(FAILURE_LOCATION);
            return;
        }
        response.sendRedirect(FAILURE_LOCATION + "&next=" + URLEncoder.encode(next, StandardCharsets.UTF_8));
    }

    private String toReason(AuthenticationException exception) {
        if (exception instanceof OAuth2AuthenticationException oauth2Exception) {
            return oauth2Exception.getError().getErrorCode();
        }
        return OAuth2ErrorCodes.SERVER_ERROR;
    }

    /** 세션 저장소 오류로 읽지 못하면 null */
    private String readLoginNext(HttpServletRequest request) {
        try {
            HttpSession session = request.getSession(false);
            if (session == null) {
                return null;
            }
            return session.getAttribute(LoginNextResolver.LOGIN_NEXT) instanceof String next ? next : null;
        } catch (RuntimeException exception) {
            return null;
        }
    }
}
