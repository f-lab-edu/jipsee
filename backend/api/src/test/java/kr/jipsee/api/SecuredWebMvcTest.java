package kr.jipsee.api;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import kr.jipsee.api.security.JipseeOidcUserService;
import kr.jipsee.api.security.JsonAuthenticationEntryPoint;
import kr.jipsee.api.security.LoginFailureHandler;
import kr.jipsee.api.security.LoginNextResolver;
import kr.jipsee.api.security.LoginSuccessHandler;
import kr.jipsee.api.security.SecurityConfig;
import kr.jipsee.api.security.SessionTerminator;
import kr.jipsee.user.service.UserService;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.annotation.AliasFor;
import org.springframework.session.SessionRepository;
import org.springframework.session.web.http.CookieSerializer;
import org.springframework.session.web.http.DefaultCookieSerializer;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * 보안 설정을 적용한 컨트롤러 슬라이스 테스트
 *
 * - 비공개 경로는 요청에 AuthUser 인증을 실어 호출
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Inherited
@WebMvcTest
@ActiveProfiles("test")
@Import({
    SecurityConfig.class,
    JsonAuthenticationEntryPoint.class,
    LoginNextResolver.class,
    JipseeOidcUserService.class,
    LoginSuccessHandler.class,
    LoginFailureHandler.class,
    SessionTerminator.class,
    SecuredWebMvcTest.SessionCookieConfiguration.class
})
@MockitoBean(types = {UserService.class, SessionRepository.class})
public @interface SecuredWebMvcTest {

    @AliasFor(annotation = WebMvcTest.class, attribute = "controllers")
    Class<?>[] value() default {};

    /** 슬라이스 테스트에는 Spring Session이 없으므로 SessionTerminator용 CookieSerializer 등록 */
    @TestConfiguration(proxyBeanMethods = false)
    class SessionCookieConfiguration {

        @Bean
        CookieSerializer cookieSerializer() {
            return new DefaultCookieSerializer();
        }
    }
}
