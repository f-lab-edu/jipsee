package kr.jipsee.api.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.time.Duration;
import org.springframework.web.filter.OncePerRequestFilter;

/** 세션 만료. 생성 뒤 절대 수명이 지났으면 무효화하고, 아니면 유휴 만료 시간과 절대 수명까지 남은 시간 중 작은 값으로 세션 수명 설정 */
public class SessionAbsoluteExpiryFilter extends OncePerRequestFilter {

    private final Duration idleTimeout;
    private final Duration absoluteLifetime;

    public SessionAbsoluteExpiryFilter(Duration idleTimeout, Duration absoluteLifetime) {
        this.idleTimeout = idleTimeout;
        this.absoluteLifetime = absoluteLifetime;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session != null) {
            Duration age = Duration.ofMillis(System.currentTimeMillis() - session.getCreationTime());
            Duration remaining = absoluteLifetime.minus(age);
            if (remaining.toSeconds() <= 0) {
                session.invalidate();
            } else {
                session.setMaxInactiveInterval((int) Math.min(idleTimeout.toSeconds(), remaining.toSeconds()));
            }
        }
        filterChain.doFilter(request, response);
    }
}
