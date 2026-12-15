package kr.jipsee.api.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.oauth2.client.web.OAuth2LoginAuthenticationFilter;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

/** 로그인 콜백 경로에서 인증 필터가 실패 처리로 넘기지 않는 예외(세션 저장소 오류 등)를 LoginFailureHandler로 넘김 */
public class LoginCallbackErrorFilter extends OncePerRequestFilter {

    private final RequestMatcher callbackMatcher = PathPatternRequestMatcher.withDefaults()
            .matcher(OAuth2LoginAuthenticationFilter.DEFAULT_FILTER_PROCESSES_URI);
    private final AuthenticationFailureHandler loginFailureHandler;

    public LoginCallbackErrorFilter(AuthenticationFailureHandler loginFailureHandler) {
        this.loginFailureHandler = loginFailureHandler;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !callbackMatcher.matches(request);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        try {
            filterChain.doFilter(request, response);
        } catch (RuntimeException exception) {
            loginFailureHandler.onAuthenticationFailure(
                    request, response, new AuthenticationServiceException("로그인 콜백 처리 실패", exception));
        }
    }
}
