package kr.jipsee.api.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import jakarta.servlet.Filter;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpSession;
import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicBoolean;
import kr.jipsee.user.dto.AuthUser;
import kr.jipsee.user.entity.Provider;
import kr.jipsee.user.entity.RestrictedAccount;
import kr.jipsee.user.entity.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.session.Session;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;

@ExtendWith(OutputCaptureExtension.class)
class OAuth2LoginIntegrationTest extends LoginIntegrationTestSupport {

    private static final String SECURITY_CONTEXT_ATTRIBUTE = "SPRING_SECURITY_CONTEXT";
    private static final String FAILURE_LOCATION_WITH_NEXT = "/login?error&next=%2Fme";

    @Autowired
    PlatformTransactionManager transactionManager;

    @Autowired
    WebApplicationContext context;

    @Nested
    @DisplayName("next 검사")
    class NextCheck {

        @ParameterizedTest
        @ValueSource(strings = {"https://evil.com", "//evil.com", "/\\evil.com", "/me\u0007"})
        @DisplayName("next가 무효한 값이면 로그인 성공 뒤 /로 이동함")
        void next가_무효한_값이면_로그인_성공_뒤_로_이동함(String next) throws Exception {
            // when
            MvcResult result = login(next, "google-sub-invalid-next");

            // then
            assertThat(result.getResponse().getStatus()).isEqualTo(302);
            assertThat(result.getResponse().getRedirectedUrl()).isEqualTo("/");
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = "//evil.com")
        @DisplayName("next가 없거나 무효한 값으로 로그인을 다시 시작하면 이전 next를 삭제함")
        void next가_없거나_무효한_값으로_로그인을_다시_시작하면_이전_next를_삭제함(String next) throws Exception {
            // given
            Cookie cookie = sessionCookie(startLogin("/me"));

            // when
            MvcResult result = callback(restartLogin(cookie, next), cookie, "google-sub-clear-next");

            // then
            assertThat(result.getResponse().getRedirectedUrl()).isEqualTo("/");
        }
    }

    @Nested
    @DisplayName("가입과 로그인")
    class SignIn {

        @Test
        @DisplayName("가입 기록이 없는 구글 계정이 로그인하면 사용자 행을 만들고 세션에는 사용자 id와 provider만 남음")
        void 가입_기록이_없는_구글_계정이_로그인하면_사용자_행을_만들고_세션에는_사용자_id와_provider만_남음() throws Exception {
            // when
            MvcResult result = login("/me", "google-sub-new");

            // then
            assertThat(result.getResponse().getStatus()).isEqualTo(302);
            assertThat(result.getResponse().getRedirectedUrl()).isEqualTo("/me");
            assertThat(userCount()).isEqualTo(1);
            Cookie cookie = sessionCookie(result);
            assertThat(cookie).isNotNull();

            Session session = sessionRepository.findById(sessionId(cookie));
            assertThat(session.getAttributeNames()).containsExactly(SECURITY_CONTEXT_ATTRIBUTE);
            Authentication authentication = session.<SecurityContext>getAttribute(SECURITY_CONTEXT_ATTRIBUTE)
                    .getAuthentication();
            assertThat(authentication).isInstanceOf(UsernamePasswordAuthenticationToken.class);
            assertThat(authentication.getPrincipal())
                    .isEqualTo(new AuthUser(userId("google-sub-new"), Provider.GOOGLE));
            assertThat(authentication.getCredentials()).isNull();
            assertThat(authentication.getDetails()).isNull();
        }

        @Test
        @DisplayName("이용 제한 시각이 있는 기존 사용자가 로그인하면 next로 이동하고 세션 쿠키를 받음")
        void 이용_제한_시각이_있는_기존_사용자가_로그인하면_next로_이동하고_세션_쿠키를_받음() throws Exception {
            // given
            User user = User.create(Provider.GOOGLE, "google-sub-restricted-user");
            ReflectionTestUtils.setField(user, "restrictedAt", LocalDateTime.of(2026, 12, 1, 0, 0));
            userRepository.save(user);

            // when
            MvcResult result = login("/me", "google-sub-restricted-user");

            // then
            assertThat(result.getResponse().getStatus()).isEqualTo(302);
            assertThat(result.getResponse().getRedirectedUrl()).isEqualTo("/me");
            assertThat(sessionCookie(result)).isNotNull();
        }

        @Test
        @DisplayName("제한 계정 확인 뒤 같은 계정의 사용자 행이 먼저 삽입되면 그 행으로 로그인함")
        void 제한_계정_확인_뒤_같은_계정의_사용자_행이_먼저_삽입되면_그_행으로_로그인함(CapturedOutput output) throws Exception {
            // given
            String sub = "google-sub-concurrent";
            TransactionTemplate requiresNew = new TransactionTemplate(transactionManager);
            requiresNew.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
            AtomicBoolean inserted = new AtomicBoolean();
            // 리포지토리 스파이는 callRealMethod를 지원하지 않아 stub하지 않은 existsById로 제한 계정 확인을 수행
            // 삽입 전에 조회해야 바깥 트랜잭션이 삽입된 행을 읽지 못해 유니크 위반이 발생
            willAnswer(invocation -> {
                        boolean exists =
                                restrictedAccountRepository.existsById(new RestrictedAccount.Key(Provider.GOOGLE, sub));
                        if (inserted.compareAndSet(false, true)) {
                            requiresNew.executeWithoutResult(
                                    status -> userRepository.save(User.create(Provider.GOOGLE, sub)));
                        }
                        return exists;
                    })
                    .given(restrictedAccountRepository)
                    .existsByProviderAndProviderUserId(any(), any());

            // when
            MvcResult result = login("/me", sub);

            // then
            assertThat(result.getResponse().getStatus()).isEqualTo(302);
            assertThat(result.getResponse().getRedirectedUrl()).isEqualTo("/me");
            assertThat(userCount()).isEqualTo(1);
            Session session = sessionRepository.findById(sessionId(sessionCookie(result)));
            Authentication authentication = session.<SecurityContext>getAttribute(SECURITY_CONTEXT_ATTRIBUTE)
                    .getAuthentication();
            assertThat(authentication.getPrincipal()).isEqualTo(new AuthUser(userId(sub), Provider.GOOGLE));
            assertThat(output.getAll()).doesNotContain(sub);
        }
    }

    @Nested
    @DisplayName("로그인 실패")
    class Failure {

        @Test
        @DisplayName("제한 계정 기록에 있는 구글 계정이 로그인하면 next를 붙여 /login?error로 이동하고 받은 쿠키는 인증되지 않음")
        void 제한_계정_기록에_있는_구글_계정이_로그인하면_next를_붙여_login_error로_이동하고_받은_쿠키는_인증되지_않음() throws Exception {
            // given
            insertRestrictedAccount("google-sub-restricted");
            MvcResult start = startLogin("/me");

            // when
            MvcResult result = callback(start, "google-sub-restricted");

            // then
            assertThat(result.getResponse().getStatus()).isEqualTo(302);
            assertThat(result.getResponse().getRedirectedUrl()).isEqualTo(FAILURE_LOCATION_WITH_NEXT);
            assertThat(userCount()).isZero();
            Cookie cookie = sessionCookie(result) != null ? sessionCookie(result) : sessionCookie(start);
            assertThat(mockMvc.perform(get("/users/me").cookie(cookie))
                            .andReturn()
                            .getResponse()
                            .getStatus())
                    .isEqualTo(401);
        }

        @Test
        @DisplayName("구글 로그인을 취소하면 next를 붙여 /login?error로 이동함")
        void 구글_로그인을_취소하면_next를_붙여_login_error로_이동함() throws Exception {
            // when
            MvcResult result = cancel(startLogin("/me"));

            // then
            assertThat(result.getResponse().getStatus()).isEqualTo(302);
            assertThat(result.getResponse().getRedirectedUrl()).isEqualTo(FAILURE_LOCATION_WITH_NEXT);
        }

        @Test
        @DisplayName("콜백 처리 중 DB 오류가 나면 next를 붙여 /login?error로 이동함")
        void 콜백_처리_중_DB_오류가_나면_next를_붙여_login_error로_이동함() throws Exception {
            // given
            willThrow(new DataAccessResourceFailureException("DB 오류"))
                    .given(restrictedAccountRepository)
                    .existsByProviderAndProviderUserId(any(), any());

            // when
            MvcResult result = login("/me", "google-sub-db-error");

            // then
            assertThat(result.getResponse().getStatus()).isEqualTo(302);
            assertThat(result.getResponse().getRedirectedUrl()).isEqualTo(FAILURE_LOCATION_WITH_NEXT);
        }

        @Test
        @DisplayName("콜백 처리 중 세션 저장소 오류가 나면 /login?error로 이동함")
        void 콜백_처리_중_세션_저장소_오류가_나면_login_error로_이동함() throws Exception {
            // given
            MvcResult start = startLogin("/me");
            willThrow(new RedisConnectionFailureException("세션 저장소 오류"))
                    .given(sessionRepository)
                    .findById(anyString());

            // when
            MvcResult result = callback(start, "google-sub-session-error");

            // then
            assertThat(result.getResponse().getStatus()).isEqualTo(302);
            assertThat(result.getResponse().getRedirectedUrl()).isEqualTo("/login?error");
        }

        @ParameterizedTest
        @ValueSource(booleans = {false, true})
        @DisplayName("로그인 성공 처리 중 세션 저장소 오류가 나면 /login?error로 이동하고 받은 쿠키는 인증되지 않음")
        void 로그인_성공_처리_중_세션_저장소_오류가_나면_login_error로_이동하고_받은_쿠키는_인증되지_않음(boolean invalidateFails) throws Exception {
            // given
            MvcResult start = startLogin("/me");
            MockMvc failingMockMvc = MockMvcBuilders.webAppContextSetup(context)
                    .addFilters(
                            context.getBean("springSessionRepositoryFilter", Filter.class),
                            failingSessionFilter("removeAttribute", LoginNextResolver.LOGIN_NEXT, invalidateFails),
                            context.getBean("springSecurityFilterChain", Filter.class))
                    .build();

            // when
            MvcResult result = failingMockMvc
                    .perform(callbackRequest(start, sessionCookie(start)).param("code", "google-sub-save-error"))
                    .andReturn();

            // then
            assertThat(result.getResponse().getStatus()).isEqualTo(302);
            assertThat(result.getResponse().getRedirectedUrl()).startsWith("/login?error");
            assertThat(mockMvc.perform(get("/users/me").cookie(sessionCookie(result)))
                            .andReturn()
                            .getResponse()
                            .getStatus())
                    .isEqualTo(401);
        }

        @Test
        @DisplayName("인증 저장이 실패하면 next를 붙여 /login?error로 이동하고 받은 쿠키는 인증되지 않음")
        void 인증_저장이_실패하면_next를_붙여_login_error로_이동하고_받은_쿠키는_인증되지_않음() throws Exception {
            // given
            MvcResult start = startLogin("/me");
            MockMvc failingMockMvc = MockMvcBuilders.webAppContextSetup(context)
                    .addFilters(
                            context.getBean("springSessionRepositoryFilter", Filter.class),
                            failingSessionFilter("setAttribute", SECURITY_CONTEXT_ATTRIBUTE, false),
                            context.getBean("springSecurityFilterChain", Filter.class))
                    .build();

            // when
            MvcResult result = failingMockMvc
                    .perform(callbackRequest(start, sessionCookie(start)).param("code", "google-sub-context-error"))
                    .andReturn();

            // then
            assertThat(result.getResponse().getStatus()).isEqualTo(302);
            assertThat(result.getResponse().getRedirectedUrl()).isEqualTo(FAILURE_LOCATION_WITH_NEXT);
            assertThat(mockMvc.perform(get("/users/me").cookie(sessionCookie(result)))
                            .andReturn()
                            .getResponse()
                            .getStatus())
                    .isEqualTo(401);
        }

        @Test
        @DisplayName("로그인 실패 사유는 로그에 남고 구글 사용자 식별자는 남지 않음")
        void 로그인_실패_사유는_로그에_남고_구글_사용자_식별자는_남지_않음(CapturedOutput output) throws Exception {
            // given
            insertRestrictedAccount("google-sub-log-restricted");

            // when
            login("/me", "google-sub-log-restricted");
            cancel(startLogin("/me"));
            willThrow(new DataAccessResourceFailureException("DB 오류 google-sub-log-db-error"))
                    .given(restrictedAccountRepository)
                    .existsByProviderAndProviderUserId(any(), any());
            login("/me", "google-sub-log-db-error");

            // then
            assertThat(output.getOut())
                    .contains("reason=ACCOUNT_REJECTED")
                    .contains("reason=access_denied")
                    .contains("reason=server_error")
                    .doesNotContain("google-sub-log-restricted")
                    .doesNotContain("google-sub-log-db-error");
        }

        @ParameterizedTest
        @ValueSource(strings = {"invalid_grant", "invalid_state_parameter"})
        @DisplayName("콜백의 error 값이 알려진 사유 코드면 로그에 그 코드를 기록함")
        void 콜백의_error_값이_알려진_사유_코드면_로그에_그_코드를_기록함(String code, CapturedOutput output) throws Exception {
            // given
            MvcResult start = startLogin("/me");

            // when
            mockMvc.perform(callbackRequest(start, sessionCookie(start)).param("error", code));

            // then
            assertThat(output.getAll()).contains("reason=" + code);
        }

        @Test
        @DisplayName("콜백의 error 값이 알려진 사유 코드가 아니면 로그에 unknown으로 기록함")
        void 콜백의_error_값이_알려진_사유_코드가_아니면_로그에_unknown으로_기록함(CapturedOutput output) throws Exception {
            // given
            MvcResult start = startLogin("/me");

            // when
            mockMvc.perform(
                    callbackRequest(start, sessionCookie(start)).param("error", "access_denied\r\nforged-line"));

            // then
            assertThat(output.getAll()).contains("reason=unknown").doesNotContain("forged-line");
        }
    }

    /** 지정한 세션 메서드와 속성 호출에서 세션 저장소 오류가 나는 요청으로 교체. invalidateFails면 이후 무효화도 실패 */
    private static Filter failingSessionFilter(String method, String attribute, boolean invalidateFails) {
        AtomicBoolean failed = new AtomicBoolean();
        return (request, response, chain) -> chain.doFilter(
                new HttpServletRequestWrapper((HttpServletRequest) request) {
                    @Override
                    public HttpSession getSession() {
                        return getSession(true);
                    }

                    @Override
                    public HttpSession getSession(boolean create) {
                        HttpSession session = super.getSession(create);
                        return session == null
                                ? null
                                : failingSession(session, failed, method, attribute, invalidateFails);
                    }
                },
                response);
    }

    private static HttpSession failingSession(
            HttpSession session,
            AtomicBoolean failed,
            String failingMethod,
            String attribute,
            boolean invalidateFails) {
        return (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(), new Class<?>[] {HttpSession.class}, (proxy, method, args) -> {
                    boolean fails = method.getName().equals(failingMethod) && attribute.equals(args[0]);
                    boolean invalidates = method.getName().equals("invalidate") && invalidateFails && failed.get();
                    if (fails || invalidates) {
                        failed.set(true);
                        throw new RedisConnectionFailureException("세션 저장소 오류");
                    }
                    return method.invoke(session, args);
                });
    }

    private void insertRestrictedAccount(String providerUserId) {
        restrictedAccountRepository.save(
                RestrictedAccount.create(Provider.GOOGLE, providerUserId, LocalDateTime.of(2026, 12, 1, 0, 0)));
    }

    private long userId(String providerUserId) {
        return userRepository
                .findByProviderAndProviderUserId(Provider.GOOGLE, providerUserId)
                .orElseThrow()
                .getId();
    }
}
