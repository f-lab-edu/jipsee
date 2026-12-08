package kr.jipsee.api.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import kr.jipsee.user.dto.AuthUser;
import lombok.RequiredArgsConstructor;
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
 * 로그인 성공 처리. 세션의 인증을 AuthUser 하나만 가진 인증으로 교체하고 loginNext로 이동
 *
 * - ID 토큰 클레임과 구글 토큰을 세션에 남기지 않음
 * - 저장 중 예외는 LoginFailureHandler로 넘김
 */
@Component
@RequiredArgsConstructor
public class LoginSuccessHandler implements AuthenticationSuccessHandler {

    private static final String DEFAULT_LOCATION = "/";

    private final SecurityContextHolderStrategy securityContextHolderStrategy =
            SecurityContextHolder.getContextHolderStrategy();
    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();
    private final LoginFailureHandler loginFailureHandler;

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request, HttpServletResponse response, Authentication authentication)
            throws IOException {
        String location;
        try {
            location = saveAuthUser(request, response, authentication);
        } catch (RuntimeException exception) {
            securityContextHolderStrategy.clearContext();
            loginFailureHandler.onAuthenticationFailure(
                    request, response, new AuthenticationServiceException("로그인 세션 저장 실패", exception));
            return;
        }
        response.sendRedirect(location);
    }

    private String saveAuthUser(
            HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        AuthUser authUser = ((JipseeOidcUserService.JipseeOidcUser) authentication.getPrincipal()).authUser();
        SecurityContext context = securityContextHolderStrategy.createEmptyContext();
        context.setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(authUser, null, AuthorityUtils.NO_AUTHORITIES));
        securityContextHolderStrategy.setContext(context);
        securityContextRepository.saveContext(context, request, response);

        HttpSession session = request.getSession();
        Object next = session.getAttribute(LoginNextResolver.LOGIN_NEXT);
        session.removeAttribute(LoginNextResolver.LOGIN_NEXT);
        return next instanceof String location ? location : DEFAULT_LOCATION;
    }
}
