package kr.jipsee.api.security;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationExchange;
import org.springframework.security.oauth2.core.oidc.IdTokenClaimNames;
import org.springframework.security.oauth2.core.oidc.endpoint.OidcParameterNames;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoderFactory;

/**
 * 구글 토큰 엔드포인트와 ID 토큰 검증 대체
 *
 * - 콜백의 인가 코드를 구글 sub로 사용
 * - ID 토큰 값은 "sub nonce" 형식이고, nonce는 인가 요청의 nonce
 */
@TestConfiguration(proxyBeanMethods = false)
public class GoogleOAuth2TestConfiguration {

    private static final String ISSUER = "https://accounts.google.com";
    private static final long TOKEN_LIFETIME_SECONDS = 3600;

    @Bean
    OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> googleAccessTokenResponseClient() {
        return grantRequest -> {
            OAuth2AuthorizationExchange exchange = grantRequest.getAuthorizationExchange();
            String sub = exchange.getAuthorizationResponse().getCode();
            Object nonce =
                    exchange.getAuthorizationRequest().getAdditionalParameters().get(OidcParameterNames.NONCE);
            return OAuth2AccessTokenResponse.withToken("google-access-token")
                    .tokenType(OAuth2AccessToken.TokenType.BEARER)
                    .expiresIn(TOKEN_LIFETIME_SECONDS)
                    .scopes(Set.of("openid"))
                    .additionalParameters(Map.of(OidcParameterNames.ID_TOKEN, sub + " " + nonce))
                    .build();
        };
    }

    @Bean
    JwtDecoderFactory<ClientRegistration> googleIdTokenDecoderFactory() {
        return clientRegistration -> token -> {
            String[] subAndNonce = token.split(" ");
            Instant now = Instant.now();
            return Jwt.withTokenValue(token)
                    .header("alg", "RS256")
                    .issuer(ISSUER)
                    .subject(subAndNonce[0])
                    .audience(List.of(clientRegistration.getClientId()))
                    .claim(IdTokenClaimNames.NONCE, subAndNonce[1])
                    .issuedAt(now)
                    .expiresAt(now.plusSeconds(TOKEN_LIFETIME_SECONDS))
                    .build();
        };
    }
}
