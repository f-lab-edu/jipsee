package kr.jipsee.api.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import kr.jipsee.RedisTestcontainersConfiguration;
import kr.jipsee.TestcontainersConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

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

    private final HttpClient httpClient =
            HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).build();

    @LocalServerPort
    int port;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Autowired
    StringRedisTemplate stringRedisTemplate;

    @AfterEach
    void deleteUsers() {
        jdbcTemplate.update("delete from restricted_account");
        jdbcTemplate.update("delete from user");
    }

    HttpResponse<Void> startLogin(String next) throws Exception {
        return get("/oauth2/authorization/google?next=" + encode(next), null);
    }

    /** 구글이 code를 sub로 한 계정의 인가 코드로 콜백 */
    HttpResponse<Void> login(String next, String sub) throws Exception {
        HttpResponse<Void> start = startLogin(next);
        String state = LoginIntegrationTestSupport.queryParam(location(start), "state");
        return get("/login/oauth2/code/google?state=" + encode(state) + "&code=" + encode(sub), sessionCookie(start));
    }

    HttpResponse<Void> get(String path, String cookie) throws IOException, InterruptedException {
        return send(HttpRequest.newBuilder(uri(path)).GET(), cookie);
    }

    HttpResponse<Void> post(String path, String cookie) throws IOException, InterruptedException {
        return send(HttpRequest.newBuilder(uri(path)).POST(HttpRequest.BodyPublishers.noBody()), cookie);
    }

    private HttpResponse<Void> send(HttpRequest.Builder builder, String cookie)
            throws IOException, InterruptedException {
        if (cookie != null) {
            builder.header("Cookie", cookie);
        }
        return httpClient.send(builder.build(), HttpResponse.BodyHandlers.discarding());
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    static String location(HttpResponse<?> response) {
        return response.headers().firstValue("Location").orElseThrow();
    }

    static List<String> sessionSetCookies(HttpResponse<?> response) {
        return response.headers().allValues("Set-Cookie").stream()
                .filter(header -> header.startsWith(SESSION_COOKIE + "="))
                .toList();
    }

    /** 응답이 마지막으로 발급한 세션 쿠키의 Cookie 헤더 값 */
    static String sessionCookie(HttpResponse<?> response) {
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
