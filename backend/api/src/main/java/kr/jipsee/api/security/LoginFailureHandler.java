package kr.jipsee.api.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import kr.jipsee.global.exception.ErrorCode;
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
 * - 사유 코드는 콜백의 error 쿼리 값일 수 있어 알려진 코드만 기록
 */
@Component
@Slf4j
public class LoginFailureHandler implements AuthenticationFailureHandler {

    private static final String FAILURE_LOCATION = "/login?error";
    private static final String UNKNOWN_REASON = "unknown";
    private static final Set<String> KNOWN_REASONS = Set.of(
            OAuth2ErrorCodes.ACCESS_DENIED,
            OAuth2ErrorCodes.INSUFFICIENT_SCOPE,
            OAuth2ErrorCodes.INVALID_CLIENT,
            OAuth2ErrorCodes.INVALID_DPOP_PROOF,
            OAuth2ErrorCodes.INVALID_GRANT,
            OAuth2ErrorCodes.INVALID_REDIRECT_URI,
            OAuth2ErrorCodes.INVALID_REQUEST,
            OAuth2ErrorCodes.INVALID_SCOPE,
            OAuth2ErrorCodes.INVALID_TOKEN,
            OAuth2ErrorCodes.SERVER_ERROR,
            OAuth2ErrorCodes.TEMPORARILY_UNAVAILABLE,
            OAuth2ErrorCodes.UNAUTHORIZED_CLIENT,
            OAuth2ErrorCodes.UNSUPPORTED_GRANT_TYPE,
            OAuth2ErrorCodes.UNSUPPORTED_RESPONSE_TYPE,
            OAuth2ErrorCodes.UNSUPPORTED_TOKEN_TYPE,
            ErrorCode.ACCOUNT_REJECTED.name(),
            // 로그인 흐름의 Spring Security 고유 사유 코드. 공개 상수가 없어 문자열로 선언
            "authorization_request_not_found",
            "client_registration_not_found",
            "invalid_id_token",
            "invalid_nonce",
            "invalid_state_parameter",
            "invalid_token_response",
            "missing_signature_verifier");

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
            String code = oauth2Exception.getError().getErrorCode();
            return KNOWN_REASONS.contains(code) ? code : UNKNOWN_REASON;
        }
        return OAuth2ErrorCodes.SERVER_ERROR;
    }

    /** 요청에 보존한 값을 먼저 읽고, 없으면 세션에서 조회. 세션 저장소 오류로 읽지 못하면 null */
    private String readLoginNext(HttpServletRequest request) {
        if (request.getAttribute(LoginNextResolver.LOGIN_NEXT) instanceof String next) {
            return next;
        }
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
