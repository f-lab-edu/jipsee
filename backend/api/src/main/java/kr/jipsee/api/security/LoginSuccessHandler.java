package kr.jipsee.api.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.regex.Pattern;
import kr.jipsee.user.dto.AuthUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Component;

/**
 * 로그인 성공 처리. 세션에 AuthUser 하나만 가진 인증을 저장하고 loginNext로 이동
 *
 * - ID 토큰 클레임과 구글 토큰을 세션에 남기지 않음
 * - 로그인 전에 SessionAbsoluteExpiryFilter로 인해 줄어들었을 수 있는 세션 유효 시간을 유휴 만료 시간으로 복원
 * - 저장 중 예외는 세션을 무효화한 뒤 LoginFailureHandler로 넘김
 */
@Component
public class LoginSuccessHandler implements AuthenticationSuccessHandler {

    private static final String DEFAULT_LOCATION = "/";
    private static final Pattern NON_ASCII = Pattern.compile("[^\\x00-\\x7F]+");

    private final SecurityContextHolderStrategy securityContextHolderStrategy =
            SecurityContextHolder.getContextHolderStrategy();
    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();
    private final LoginFailureHandler loginFailureHandler;
    private final Duration sessionTimeout;

    LoginSuccessHandler(
            LoginFailureHandler loginFailureHandler, @Value("${spring.session.timeout}") Duration sessionTimeout) {
        this.loginFailureHandler = loginFailureHandler;
        this.sessionTimeout = sessionTimeout;
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request, HttpServletResponse response, Authentication authentication)
            throws IOException {
        String location;
        try {
            location = saveAuthUser(request, response, authentication);
        } catch (RuntimeException exception) {
            securityContextHolderStrategy.clearContext();
            invalidateSession(request);
            loginFailureHandler.onAuthenticationFailure(
                    request, response, new AuthenticationServiceException("로그인 세션 저장 실패", exception));
            return;
        }
        response.sendRedirect(encodeNonAscii(location));
    }

    private String saveAuthUser(
            HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        AuthUser authUser = ((JipseeOidcUserService.JipseeOidcUser) authentication.getPrincipal()).authUser();
        SecurityContext context = securityContextHolderStrategy.createEmptyContext();
        context.setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(authUser, null, AuthorityUtils.NO_AUTHORITIES));
        securityContextHolderStrategy.setContext(context);

        HttpSession session = request.getSession();
        session.setMaxInactiveInterval((int) sessionTimeout.toSeconds());
        Object next = session.getAttribute(LoginNextResolver.LOGIN_NEXT);
        // 저장 실패 시 세션을 무효화하므로 실패 처리에서 쓸 next를 요청에 보존
        request.setAttribute(LoginNextResolver.LOGIN_NEXT, next);
        session.removeAttribute(LoginNextResolver.LOGIN_NEXT);
        // 인증 저장은 마지막에 수행. 앞 단계가 실패하면 인증이 저장되지 않음
        securityContextRepository.saveContext(context, request, response);
        return next instanceof String location ? location : DEFAULT_LOCATION;
    }

    /** ASCII 밖의 문자만 UTF-8 퍼센트 인코딩. Tomcat은 인코딩하지 않으면 Location 헤더를 생략 */
    private String encodeNonAscii(String location) {
        return NON_ASCII
                .matcher(location)
                .replaceAll(match -> URLEncoder.encode(match.group(), StandardCharsets.UTF_8));
    }

    /** 저장소 오류로 무효화하지 못해도 실패 응답은 유지 */
    private void invalidateSession(HttpServletRequest request) {
        try {
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.invalidate();
            }
        } catch (RuntimeException exception) {
            return;
        }
    }
}
