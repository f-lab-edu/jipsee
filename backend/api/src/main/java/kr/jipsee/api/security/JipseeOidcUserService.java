package kr.jipsee.api.security;

import kr.jipsee.global.exception.BusinessException;
import kr.jipsee.user.dto.AuthUser;
import kr.jipsee.user.entity.Provider;
import kr.jipsee.user.service.UserService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.oidc.IdTokenClaimNames;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Component;

/**
 * 구글 ID 토큰의 sub로 로그인 판정
 *
 * - BusinessException은 ErrorCode 이름을 사유 코드로 한 OAuth2AuthenticationException으로 변환
 * - 그 밖의 예외는 사유 코드 server_error로 변환
 */
@Component
public class JipseeOidcUserService implements OAuth2UserService<OidcUserRequest, OidcUser> {

    private final OidcUserService delegate = new OidcUserService();
    private final UserService userService;

    JipseeOidcUserService(UserService userService) {
        this.userService = userService;
        // ID 토큰의 sub만 사용하므로 구글 userinfo 엔드포인트는 호출하지 않음
        delegate.setRetrieveUserInfo(userRequest -> false);
    }

    @Override
    public OidcUser loadUser(OidcUserRequest userRequest) {
        OidcUser oidcUser = delegate.loadUser(userRequest);
        try {
            return new JipseeOidcUser(oidcUser, loginOrSignUp(oidcUser.getSubject()));
        } catch (BusinessException exception) {
            throw new OAuth2AuthenticationException(
                    new OAuth2Error(exception.getErrorCode().name()), exception);
        } catch (RuntimeException exception) {
            throw new OAuth2AuthenticationException(new OAuth2Error(OAuth2ErrorCodes.SERVER_ERROR), exception);
        }
    }

    private AuthUser loginOrSignUp(String providerUserId) {
        try {
            return userService.loginOrSignUp(Provider.GOOGLE, providerUserId);
        } catch (DataIntegrityViolationException exception) {
            // 동시 최초 로그인의 유니크 위반. 호출 쪽에 트랜잭션이 없으므로 다시 호출하면 새 트랜잭션에서 기존 행 조회
            return userService.loginOrSignUp(Provider.GOOGLE, providerUserId);
        }
    }

    /** 로그인 판정 결과를 함께 가진 OidcUser */
    static final class JipseeOidcUser extends DefaultOidcUser {

        private final AuthUser authUser;

        private JipseeOidcUser(OidcUser oidcUser, AuthUser authUser) {
            super(oidcUser.getAuthorities(), oidcUser.getIdToken(), oidcUser.getUserInfo(), IdTokenClaimNames.SUB);
            this.authUser = authUser;
        }

        AuthUser authUser() {
            return authUser;
        }
    }
}
