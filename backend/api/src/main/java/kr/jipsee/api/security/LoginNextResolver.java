package kr.jipsee.api.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestRedirectFilter;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.stereotype.Component;

/** 로그인 시작 요청의 next를 검사해 유효하면 세션 loginNext에 저장하고, 무효하거나 없으면 기존 loginNext 삭제 */
@Component
public class LoginNextResolver implements OAuth2AuthorizationRequestResolver {

    public static final String LOGIN_NEXT = "loginNext";

    private static final String NEXT_PARAMETER = "next";

    private final OAuth2AuthorizationRequestResolver delegate;

    LoginNextResolver(ClientRegistrationRepository clientRegistrationRepository) {
        this.delegate = new DefaultOAuth2AuthorizationRequestResolver(
                clientRegistrationRepository,
                OAuth2AuthorizationRequestRedirectFilter.DEFAULT_AUTHORIZATION_REQUEST_BASE_URI);
    }

    @Override
    public OAuth2AuthorizationRequest resolve(HttpServletRequest request) {
        OAuth2AuthorizationRequest authorizationRequest = delegate.resolve(request);
        if (authorizationRequest != null) {
            storeNext(request);
        }
        return authorizationRequest;
    }

    @Override
    public OAuth2AuthorizationRequest resolve(HttpServletRequest request, String clientRegistrationId) {
        return delegate.resolve(request, clientRegistrationId);
    }

    private void storeNext(HttpServletRequest request) {
        String next = request.getParameter(NEXT_PARAMETER);
        if (isValid(next)) {
            request.getSession().setAttribute(LOGIN_NEXT, next);
            return;
        }

        HttpSession session = request.getSession(false);
        if (session != null) {
            session.removeAttribute(LOGIN_NEXT);
        }
    }

    /** /로 시작하고 //로 시작하지 않으며 역슬래시와 제어 문자가 없는 경로만 유효 */
    private boolean isValid(String next) {
        return next != null
                && next.startsWith("/")
                && !next.startsWith("//")
                && next.indexOf('\\') < 0
                && next.chars().noneMatch(Character::isISOControl);
    }
}
