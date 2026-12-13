package kr.jipsee.api.security;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.security.autoconfigure.actuate.web.servlet.EndpointRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.ObjectPostProcessor;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.oauth2.client.web.OAuth2LoginAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.context.NullSecurityContextRepository;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.context.request.async.WebAsyncManagerIntegrationFilter;
import org.springframework.security.web.savedrequest.NullRequestCache;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

/**
 * 보안 설정
 *
 * - management 체인: actuator 엔드포인트는 모두 허용(management 포트에서만 노출)
 * - 공개 조회 체인: 건물과 데이터 출처 조회는 세션을 조회하지 않음. 세션 저장소 장애에도 응답
 * - 앱 체인: 공개 경로 외에는 로그인 필요. BFF가 CSRF 토큰을 전달하지 않으므로 CSRF 비활성
 */
@Configuration
public class SecurityConfig {

    @Bean
    @Order(1)
    SecurityFilterChain managementSecurityFilterChain(HttpSecurity http) {
        return http.securityMatcher(EndpointRequest.toAnyEndpoint())
                .authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll())
                .build();
    }

    @Bean
    @Order(2)
    SecurityFilterChain publicSecurityFilterChain(HttpSecurity http) {
        return http.securityMatcher(PublicLookupCookieFilter.PUBLIC_LOOKUP)
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(AbstractHttpConfigurer::disable)
                .securityContext(context -> context.securityContextRepository(new NullSecurityContextRepository()))
                .requestCache(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll())
                .build();
    }

    @Bean
    @Order(3)
    SecurityFilterChain appSecurityFilterChain(
            HttpSecurity http,
            JsonAuthenticationEntryPoint authenticationEntryPoint,
            LoginNextResolver loginNextResolver,
            JipseeOidcUserService oidcUserService,
            LoginSuccessHandler loginSuccessHandler,
            LoginFailureHandler loginFailureHandler,
            SessionTerminator sessionTerminator,
            @Value("${spring.session.timeout}") Duration sessionTimeout,
            @Value("${server.servlet.session.cookie.max-age}") Duration sessionLifetime) {
        return http.csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .requestCache(requestCache -> requestCache.requestCache(new NullRequestCache()))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/oauth2/**", "/login/oauth2/**", "/error")
                        .permitAll()
                        .requestMatchers(HttpMethod.POST, "/logout")
                        .permitAll()
                        .anyRequest()
                        .authenticated())
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(authenticationEntryPoint))
                .sessionManagement(management -> management.sessionFixation(fixation -> fixation.migrateSession()))
                .oauth2Login(oauth2 -> oauth2.authorizationEndpoint(
                                authorization -> authorization.authorizationRequestResolver(loginNextResolver))
                        .userInfoEndpoint(userInfo -> userInfo.oidcUserService(oidcUserService))
                        .authorizedClientRepository(new NoOpAuthorizedClientRepository())
                        .successHandler(loginSuccessHandler)
                        .failureHandler(loginFailureHandler)
                        .withObjectPostProcessor(requestScopedSecurityContext()))
                .logout(logout -> logout.logoutRequestMatcher(
                                PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/logout"))
                        .invalidateHttpSession(false)
                        .addLogoutHandler(sessionTerminator)
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
                .addFilterAfter(
                        new LoginCallbackErrorFilter(loginFailureHandler), WebAsyncManagerIntegrationFilter.class)
                .addFilterBefore(
                        new SessionAbsoluteExpiryFilter(sessionTimeout, sessionLifetime),
                        SecurityContextHolderFilter.class)
                .build();
    }

    /**
     * 로그인 인증 필터는 세션에 저장하지 않음. 세션에는 LoginSuccessHandler만 저장
     * - 설정기의 securityContextRepository 지정은 SecurityContextConfigurer의 저장소로 다시 설정되어 필터에 직접 지정
     */
    private static ObjectPostProcessor<OAuth2LoginAuthenticationFilter> requestScopedSecurityContext() {
        return new ObjectPostProcessor<>() {
            @Override
            public <O extends OAuth2LoginAuthenticationFilter> O postProcess(O filter) {
                filter.setSecurityContextRepository(new RequestAttributeSecurityContextRepository());
                return filter;
            }
        };
    }
}
