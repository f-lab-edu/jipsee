package kr.jipsee.api.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import jakarta.servlet.http.Cookie;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import kr.jipsee.RedisTestcontainersConfiguration;
import kr.jipsee.TestcontainersConfiguration;
import kr.jipsee.user.repository.RestrictedAccountRepository;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.session.data.redis.RedisSessionRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.util.UriComponentsBuilder;

/** 구글 로그인 흐름 통합 테스트 공통. MySQL, Redis 테스트 컨테이너와 구글 대체 빈 사용 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, RedisTestcontainersConfiguration.class, GoogleOAuth2TestConfiguration.class
})
abstract class LoginIntegrationTestSupport {

    static final String SESSION_COOKIE = "SESSION";
    static final String SESSION_KEY_PREFIX = "spring:session:sessions:";

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Autowired
    StringRedisTemplate stringRedisTemplate;

    @MockitoSpyBean
    RestrictedAccountRepository restrictedAccountRepository;

    @MockitoSpyBean
    RedisSessionRepository sessionRepository;

    @AfterEach
    void deleteUsers() {
        jdbcTemplate.update("delete from restricted_account");
        jdbcTemplate.update("delete from user");
    }

    MvcResult startLogin(String next) throws Exception {
        return mockMvc.perform(get("/oauth2/authorization/google").param("next", next))
                .andReturn();
    }

    /** 구글이 code를 sub로 한 계정의 인가 코드로 콜백 */
    MvcResult callback(MvcResult start, String sub) throws Exception {
        return mockMvc.perform(callbackRequest(start, sessionCookie(start)).param("code", sub))
                .andReturn();
    }

    /** 구글 로그인 취소 콜백 */
    MvcResult cancel(MvcResult start) throws Exception {
        return mockMvc.perform(callbackRequest(start, sessionCookie(start)).param("error", "access_denied"))
                .andReturn();
    }

    MvcResult login(String next, String sub) throws Exception {
        return callback(startLogin(next), sub);
    }

    /** 기존 세션 쿠키로 로그인 시작. next가 null이면 파라미터 없음 */
    MvcResult restartLogin(Cookie cookie, String next) throws Exception {
        MockHttpServletRequestBuilder request =
                get("/oauth2/authorization/google").cookie(cookie);
        if (next != null) {
            request.param("next", next);
        }
        return mockMvc.perform(request).andReturn();
    }

    /** restartLogin 뒤의 콜백. 기존 세션은 새 쿠키를 발급하지 않아 쿠키를 직접 전달 */
    MvcResult callback(MvcResult start, Cookie cookie, String sub) throws Exception {
        return mockMvc.perform(callbackRequest(start, cookie).param("code", sub))
                .andReturn();
    }

    static MockHttpServletRequestBuilder callbackRequest(MvcResult start, Cookie cookie) {
        return get("/login/oauth2/code/google")
                .param("state", queryParam(start.getResponse().getRedirectedUrl(), "state"))
                .cookie(cookie);
    }

    static Cookie sessionCookie(MvcResult result) {
        return result.getResponse().getCookie(SESSION_COOKIE);
    }

    static String sessionId(Cookie cookie) {
        return new String(Base64.getDecoder().decode(cookie.getValue()), StandardCharsets.UTF_8);
    }

    static List<String> sessionSetCookies(MvcResult result) {
        return result.getResponse().getHeaders("Set-Cookie").stream()
                .filter(header -> header.startsWith(SESSION_COOKIE + "="))
                .toList();
    }

    static String queryParam(String url, String name) {
        String value =
                UriComponentsBuilder.fromUriString(url).build().getQueryParams().getFirst(name);
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    long userCount() {
        return jdbcTemplate.queryForObject("select count(*) from user", Long.class);
    }
}
