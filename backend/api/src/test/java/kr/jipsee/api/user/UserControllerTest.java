package kr.jipsee.api.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.mockingDetails;

import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import kr.jipsee.RedisTestcontainersConfiguration;
import kr.jipsee.TestcontainersConfiguration;
import kr.jipsee.api.security.GoogleOAuth2TestConfiguration;
import kr.jipsee.user.entity.Provider;
import kr.jipsee.user.entity.RestrictedAccount;
import kr.jipsee.user.entity.User;
import kr.jipsee.user.repository.RestrictedAccountRepository;
import kr.jipsee.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.invocation.InvocationOnMock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.client.ExchangeResult;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.web.util.UriComponentsBuilder;

/** 내 정보 API 통합 테스트. 실제 서버의 Set-Cookie 개수를 확인하므로 내장 서버에 HTTP로 요청 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, RedisTestcontainersConfiguration.class, GoogleOAuth2TestConfiguration.class
})
class UserControllerTest {

    private static final String SESSION_COOKIE = "SESSION";
    private static final String SESSION_KEY_PREFIX = "spring:session:sessions:";
    private static final String SUB = "google-sub-user-api";

    private RestTestClient restTestClient;

    @LocalServerPort
    int port;

    @Autowired
    StringRedisTemplate stringRedisTemplate;

    @MockitoSpyBean
    UserRepository userRepository;

    @Autowired
    RestrictedAccountRepository restrictedAccountRepository;

    /** 로그인의 302 응답을 확인하므로 리다이렉트를 따라가지 않는 클라이언트 사용 */
    @BeforeEach
    void createClient() {
        HttpClient httpClient = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        restTestClient = RestTestClient.bindToServer(new JdkClientHttpRequestFactory(httpClient))
                .build();
    }

    @AfterEach
    void deleteUsers() {
        restrictedAccountRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();
    }

    @Nested
    @DisplayName("내 정보 조회")
    class GetMe {

        @Test
        @DisplayName("로그인 세션으로 조회하면 200과 로그인 수단을 반환함")
        void 로그인_세션으로_조회하면_200과_로그인_수단을_반환함() {
            // given
            String cookie = login();

            // when
            RestTestClient.ResponseSpec result = send(HttpMethod.GET, "/users/me", cookie);

            // then
            result.expectStatus()
                    .isOk()
                    .expectBody()
                    .json("{\"data\":{\"provider\":\"GOOGLE\"}}", JsonCompareMode.STRICT);
        }

        @Test
        @DisplayName("세션 쿠키 없이 조회하면 401 UNAUTHENTICATED를 반환하고 쿠키를 발급하지 않음")
        void 세션_쿠키_없이_조회하면_401_UNAUTHENTICATED를_반환하고_쿠키를_발급하지_않음() {
            // when
            RestTestClient.ResponseSpec result = send(HttpMethod.GET, "/users/me", null);

            // then
            ExchangeResult response = expectUnauthenticated(result);
            assertThat(response.getResponseHeaders().getOrEmpty("Set-Cookie")).isEmpty();
        }

        @Test
        @DisplayName("사용자 행이 없으면 401을 반환하고 세션과 쿠키를 삭제함")
        void 사용자_행이_없으면_401을_반환하고_세션과_쿠키를_삭제함() {
            // given
            String cookie = login();
            userRepository.deleteAllInBatch();

            // when
            RestTestClient.ResponseSpec result = send(HttpMethod.GET, "/users/me", cookie);

            // then
            assertSessionDeleted(expectUnauthenticated(result), cookie);
        }
    }

    @Nested
    @DisplayName("탈퇴")
    class Withdraw {

        @Test
        @DisplayName("이용 제한이 없는 사용자가 탈퇴하면 204와 함께 사용자 행과 세션을 삭제함")
        void 이용_제한이_없는_사용자가_탈퇴하면_204와_함께_사용자_행과_세션을_삭제함() {
            // given
            String cookie = login();

            // when
            RestTestClient.ResponseSpec result = send(HttpMethod.DELETE, "/users/me", cookie);

            // then
            assertSessionDeleted(result.expectStatus().isNoContent().returnResult(), cookie);
            assertThat(userRepository.count()).isZero();
            assertThat(restrictedAccountRepository.count()).isZero();
        }

        @Test
        @DisplayName("이용 제한 사용자가 탈퇴하면 204와 함께 사용자 행을 삭제하고 제한 계정 기록을 생성함")
        void 이용_제한_사용자가_탈퇴하면_204와_함께_사용자_행을_삭제하고_제한_계정_기록을_생성함() {
            // given
            String cookie = login();
            LocalDateTime restrictedAt = LocalDateTime.of(2026, 12, 1, 0, 0);
            restrict(restrictedAt);

            // when
            RestTestClient.ResponseSpec result = send(HttpMethod.DELETE, "/users/me", cookie);

            // then
            result.expectStatus().isNoContent();
            assertThat(userRepository.count()).isZero();
            assertThat(restrictedAccountRepository.findAll())
                    .extracting(
                            RestrictedAccount::getProvider,
                            RestrictedAccount::getProviderUserId,
                            RestrictedAccount::getRestrictedAt)
                    .containsExactly(tuple(Provider.GOOGLE, SUB, restrictedAt));
        }

        @Test
        @DisplayName("사용자 행이 없으면 401을 반환하고 세션과 쿠키를 삭제함")
        void 사용자_행이_없으면_401을_반환하고_세션과_쿠키를_삭제함() {
            // given
            String cookie = login();
            userRepository.deleteAllInBatch();

            // when
            RestTestClient.ResponseSpec result = send(HttpMethod.DELETE, "/users/me", cookie);

            // then
            assertSessionDeleted(expectUnauthenticated(result), cookie);
        }
    }

    @Nested
    @DisplayName("예외 응답")
    class ErrorResponses {

        @ParameterizedTest
        @ValueSource(strings = {"내부 상태 오류", "Session was invalidated"})
        @DisplayName("세션이 남아 있는 요청에서 IllegalStateException이 발생하면 500 INTERNAL_ERROR를 반환함")
        void 세션이_남아_있는_요청에서_IllegalStateException이_발생하면_500_INTERNAL_ERROR를_반환함(String message) {
            // given
            String cookie = login();
            willThrow(new IllegalStateException(message)).given(userRepository).findById(any());

            // when
            RestTestClient.ResponseSpec result = send(HttpMethod.GET, "/users/me", cookie);

            // then
            result.expectStatus().isEqualTo(500).expectBody().jsonPath("$.code").isEqualTo("INTERNAL_ERROR");
        }
    }

    @Nested
    @DisplayName("동시 요청")
    class Concurrent {

        @Test
        @DisplayName("탈퇴 요청 2개가 동시에 처리되면 204와 401을 반환함")
        void 탈퇴_요청_2개가_동시에_처리되면_204와_401을_반환함() throws Exception {
            // given
            String cookie = login();
            meetBeforeLockedRead();

            // when
            List<Integer> statuses = withdrawTwice(cookie);

            // then
            assertThat(statuses).containsExactlyInAnyOrder(204, 401);
            assertThat(userRepository.count()).isZero();
        }

        @Test
        @DisplayName("이용 제한 사용자의 탈퇴 요청 2개가 동시에 처리되면 204와 401을 반환하고 제한 계정 기록은 1개임")
        void 이용_제한_사용자의_탈퇴_요청_2개가_동시에_처리되면_204와_401을_반환하고_제한_계정_기록은_1개임() throws Exception {
            // given
            String cookie = login();
            restrict(LocalDateTime.of(2026, 12, 1, 0, 0));
            meetBeforeLockedRead();

            // when
            List<Integer> statuses = withdrawTwice(cookie);

            // then
            assertThat(statuses).containsExactlyInAnyOrder(204, 401);
            assertThat(userRepository.count()).isZero();
            assertThat(restrictedAccountRepository.count()).isEqualTo(1);
        }

        @Test
        @DisplayName("조회 처리 중에 같은 세션으로 탈퇴하면 조회 요청은 401을 반환함")
        void 조회_처리_중에_같은_세션으로_탈퇴하면_조회_요청은_401을_반환함() throws Exception {
            // given
            String cookie = login();
            CountDownLatch read = new CountDownLatch(1);
            CountDownLatch withdrawn = new CountDownLatch(1);
            AtomicBoolean first = new AtomicBoolean(true);
            willAnswer(invocation -> {
                        Object user = delegate(invocation);
                        if (first.compareAndSet(true, false)) {
                            read.countDown();
                            withdrawn.await(10, TimeUnit.SECONDS);
                        }
                        return user;
                    })
                    .given(userRepository)
                    .findById(any());
            CompletableFuture<RestTestClient.ResponseSpec> query =
                    CompletableFuture.supplyAsync(() -> send(HttpMethod.GET, "/users/me", cookie));
            assertThat(read.await(10, TimeUnit.SECONDS)).isTrue();

            // when
            int withdrawStatus = status(HttpMethod.DELETE, cookie);
            withdrawn.countDown();

            // then
            assertThat(withdrawStatus).isEqualTo(204);
            expectUnauthenticated(query.get(10, TimeUnit.SECONDS));
        }

        @Test
        @DisplayName("사용자 확인 뒤 삭제 전에 다른 탈퇴가 커밋되면 401을 반환함")
        void 사용자_확인_뒤_삭제_전에_다른_탈퇴가_커밋되면_401을_반환함() {
            // given
            String cookie = login();
            willAnswer(invocation -> {
                        // 탈퇴 처리의 잠금 조회 직전에 다른 트랜잭션에서 삭제
                        CompletableFuture.runAsync(userRepository::deleteAllInBatch)
                                .get(10, TimeUnit.SECONDS);
                        return delegate(invocation);
                    })
                    .given(userRepository)
                    .findWithLockById(anyLong());

            // when
            RestTestClient.ResponseSpec result = send(HttpMethod.DELETE, "/users/me", cookie);

            // then
            assertSessionDeleted(expectUnauthenticated(result), cookie);
        }

        /** 두 탈퇴 요청이 모두 사용자 확인을 마친 뒤에 잠금 조회를 시작하도록 대기 */
        private void meetBeforeLockedRead() {
            CyclicBarrier barrier = new CyclicBarrier(2);
            willAnswer(invocation -> {
                        barrier.await(10, TimeUnit.SECONDS);
                        return delegate(invocation);
                    })
                    .given(userRepository)
                    .findWithLockById(anyLong());
        }

        private List<Integer> withdrawTwice(String cookie) throws Exception {
            CompletableFuture<Integer> one = CompletableFuture.supplyAsync(() -> status(HttpMethod.DELETE, cookie));
            CompletableFuture<Integer> other = CompletableFuture.supplyAsync(() -> status(HttpMethod.DELETE, cookie));
            return List.of(one.get(20, TimeUnit.SECONDS), other.get(20, TimeUnit.SECONDS));
        }

        private int status(HttpMethod method, String cookie) {
            return send(method, "/users/me", cookie).returnResult().getStatus().value();
        }

        /** 리포지토리 스파이는 callRealMethod를 지원하지 않아 기본 응답으로 실제 리포지토리 호출 */
        private Object delegate(InvocationOnMock invocation) throws Throwable {
            return mockingDetails(userRepository)
                    .getMockCreationSettings()
                    .getDefaultAnswer()
                    .answer(invocation);
        }
    }

    /** 구글 로그인 흐름을 거친 세션의 Cookie 헤더 값 */
    private String login() {
        ExchangeResult start =
                send(HttpMethod.GET, "/oauth2/authorization/google", null).returnResult();
        String state = UriComponentsBuilder.fromUri(start.getResponseHeaders().getLocation())
                .build()
                .getQueryParams()
                .getFirst("state");
        String callback = UriComponentsBuilder.fromPath("/login/oauth2/code/google")
                .queryParam("state", "{state}")
                .queryParam("code", SUB)
                .encode()
                .buildAndExpand(URLDecoder.decode(state, StandardCharsets.UTF_8))
                .toUriString();
        return sessionCookie(
                send(HttpMethod.GET, callback, sessionCookie(start)).returnResult());
    }

    private RestTestClient.ResponseSpec send(HttpMethod method, String path, String cookie) {
        RestTestClient.RequestBodySpec request =
                restTestClient.method(method).uri(URI.create("http://localhost:" + port + path));
        if (cookie != null) {
            request.header("Cookie", cookie);
        }
        return request.exchange();
    }

    private static List<String> sessionSetCookies(ExchangeResult response) {
        return response.getResponseHeaders().getOrEmpty("Set-Cookie").stream()
                .filter(header -> header.startsWith(SESSION_COOKIE + "="))
                .toList();
    }

    private static String sessionCookie(ExchangeResult response) {
        String setCookie = sessionSetCookies(response).getLast();
        return setCookie.substring(0, setCookie.indexOf(';'));
    }

    private void restrict(LocalDateTime restrictedAt) {
        User user = userRepository
                .findByProviderAndProviderUserId(Provider.GOOGLE, SUB)
                .orElseThrow();
        ReflectionTestUtils.setField(user, "restrictedAt", restrictedAt);
        userRepository.save(user);
    }

    private ExchangeResult expectUnauthenticated(RestTestClient.ResponseSpec result) {
        return result.expectStatus()
                .isUnauthorized()
                .expectHeader()
                .contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.code")
                .isEqualTo("UNAUTHENTICATED")
                .jsonPath("$.detail")
                .isEqualTo("로그인이 필요해요.")
                .returnResult();
    }

    private void assertSessionDeleted(ExchangeResult response, String cookie) {
        assertThat(sessionSetCookies(response)).singleElement().asString().contains("Max-Age=0");
        String value = cookie.substring((SESSION_COOKIE + "=").length());
        String sessionId = new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
        assertThat(stringRedisTemplate.hasKey(SESSION_KEY_PREFIX + sessionId)).isFalse();
    }
}
