package kr.jipsee.api.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 공개 조회 요청의 쿠키 제외. 세션 저장소를 조회하지 않아 세션 저장소 장애에도 응답
 *
 * - 보안 체인 밖의 DispatcherServlet도 세션을 조회하므로 Spring Session 필터보다 먼저 실행
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class PublicLookupCookieFilter extends OncePerRequestFilter {

    static final RequestMatcher PUBLIC_LOOKUP = new OrRequestMatcher(
            PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.GET, "/buildings/**"),
            PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.GET, "/data-sources"));

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !PUBLIC_LOOKUP.matches(request);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        filterChain.doFilter(
                new HttpServletRequestWrapper(request) {
                    @Override
                    public Cookie[] getCookies() {
                        return null;
                    }
                },
                response);
    }
}
