package kr.jipsee.api.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import kr.jipsee.RedisTestcontainersConfiguration;
import kr.jipsee.TestcontainersConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.client.ExchangeResult;
import org.springframework.test.web.servlet.client.RestTestClient;

/**
 * 세션 쿠키 속성을 확인하는 로그인 통합 테스트 공통. 내장 서버에 HTTP로 요청
 *
 * - Boot는 server.servlet.session.cookie 설정을 내장 서버 실행일 때만 세션 쿠키에 적용하므로 MockMvc 대신 사용
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, RedisTestcontainersConfiguration.class, GoogleOAuth2TestConfiguration.class
})
abstract class ServerLoginTestSupport {

    static final String SESSION_COOKIE = "SESSION";
    static final String SESSION_KEY_PREFIX = "spring:session:sessions:";

    private RestTestClient restTestClient;

    @LocalServerPort
    int port;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Autowired
    StringRedisTemplate stringRedisTemplate;

    /** 302 응답을 확인하므로 리다이렉트를 따라가지 않는 클라이언트 사용 */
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
        jdbcTemplate.update("delete from restricted_account");
        jdbcTemplate.update("delete from user");
    }

    ExchangeResult startLogin(String next) {
        return get("/oauth2/authorization/google?next=" + encode(next), null);
    }

    /** 구글이 code를 sub로 한 계정의 인가 코드로 콜백 */
    ExchangeResult login(String next, String sub) {
        ExchangeResult start = startLogin(next);
        String state = LoginIntegrationTestSupport.queryParam(location(start), "state");
        return get("/login/oauth2/code/google?state=" + encode(state) + "&code=" + encode(sub), sessionCookie(start));
    }

    ExchangeResult get(String path, String cookie) {
        return send(restTestClient.get().uri(uri(path)), cookie);
    }

    ExchangeResult post(String path, String cookie) {
        return send(restTestClient.post().uri(uri(path)), cookie);
    }

    private ExchangeResult send(RestTestClient.RequestHeadersSpec<?> request, String cookie) {
        if (cookie != null) {
            request.header("Cookie", cookie);
        }
        return request.exchange().returnResult(byte[].class);
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    static String location(ExchangeResult response) {
        return response.getResponseHeaders().getLocation().toString();
    }

    static List<String> sessionSetCookies(ExchangeResult response) {
        return response.getResponseHeaders().getOrEmpty("Set-Cookie").stream()
                .filter(header -> header.startsWith(SESSION_COOKIE + "="))
                .toList();
    }

    /** 응답이 마지막으로 발급한 세션 쿠키의 Cookie 헤더 값 */
    static String sessionCookie(ExchangeResult response) {
        String setCookie = sessionSetCookies(response).getLast();
        return setCookie.substring(0, setCookie.indexOf(';'));
    }

    static String sessionId(String cookie) {
        String value = cookie.substring((SESSION_COOKIE + "=").length());
        return new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
    }

    static void assertDeleteCookie(List<String> sessionSetCookies) {
        assertThat(sessionSetCookies).hasSize(1);
        assertThat(sessionSetCookies.getFirst())
                .startsWith(SESSION_COOKIE + "=;")
                .contains("Max-Age=0")
                .contains("Path=/;")
                .doesNotContain("Domain=");
    }
}
