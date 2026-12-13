package kr.jipsee.api.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.test.web.servlet.MvcResult;

class SessionAbsoluteExpiryFilterTest extends LoginIntegrationTestSupport {

    private static final String CREATION_TIME_FIELD = "creationTime";

    @Nested
    @DisplayName("로그인 세션")
    class LoggedInSession {

        @Test
        @DisplayName("생성 90일이 지난 세션으로 요청하면 401을 반환함")
        void 생성_90일이_지난_세션으로_요청하면_401을_반환함() throws Exception {
            // given
            Cookie cookie = sessionCookie(login("/me", "google-sub-expired"));
            setCreationTime(cookie, Instant.now().minus(Duration.ofDays(90)));

            // when
            int status = meStatus(cookie);

            // then
            assertThat(status).isEqualTo(401);
        }

        @Test
        @DisplayName("생성 1일이 지난 세션으로 요청하면 저장소의 남은 만료가 14일로 갱신됨")
        void 생성_1일이_지난_세션으로_요청하면_저장소의_남은_만료가_14일로_갱신됨() throws Exception {
            // given
            Cookie cookie = sessionCookie(login("/me", "google-sub-one-day"));
            setCreationTime(cookie, Instant.now().minus(Duration.ofDays(1)));
            stringRedisTemplate.expire(SESSION_KEY_PREFIX + sessionId(cookie), Duration.ofDays(1));

            // when
            meStatus(cookie);

            // then
            long idleTimeout = Duration.ofDays(14).toSeconds();
            assertThat(expireSeconds(cookie)).isBetween(idleTimeout - 60, idleTimeout);
        }

        @Test
        @DisplayName("생성 89일이 지난 세션으로 요청하면 저장소의 남은 만료가 1일 이하임")
        void 생성_89일이_지난_세션으로_요청하면_저장소의_남은_만료가_1일_이하임() throws Exception {
            // given
            Cookie cookie = sessionCookie(login("/me", "google-sub-near-limit"));
            setCreationTime(cookie, Instant.now().minus(Duration.ofDays(89)));

            // when
            meStatus(cookie);

            // then
            assertThat(expireSeconds(cookie))
                    .isPositive()
                    .isLessThanOrEqualTo(Duration.ofDays(1).toSeconds());
        }
    }

    @Nested
    @DisplayName("로그인 전 세션")
    class PreLoginSession {

        @Test
        @DisplayName("생성 89일이 지난 로그인 전 세션에서 로그인하면 세션 ID가 바뀌고 저장소 만료가 로그인 시각부터 14일임")
        void 생성_89일이_지난_로그인_전_세션에서_로그인하면_세션_ID가_바뀌고_저장소_만료가_로그인_시각부터_14일임() throws Exception {
            // given
            Cookie preLogin = sessionCookie(startLogin("/me"));
            setCreationTime(preLogin, Instant.now().minus(Duration.ofDays(89)));

            // when
            MvcResult result = callback(restartLogin(preLogin, "/me"), preLogin, "google-sub-pre-login");

            // then
            long lifetime = Duration.ofDays(14).toSeconds();
            Cookie loggedIn = sessionCookie(result);
            assertThat(sessionId(loggedIn)).isNotEqualTo(sessionId(preLogin));
            assertThat(expireSeconds(loggedIn)).isBetween(lifetime - 60, lifetime);
            assertThat(meStatus(loggedIn)).isNotEqualTo(401);
            assertThat(expireSeconds(loggedIn)).isBetween(lifetime - 60, lifetime);
        }
    }

    private int meStatus(Cookie cookie) throws Exception {
        return mockMvc.perform(get("/users/me").cookie(cookie))
                .andReturn()
                .getResponse()
                .getStatus();
    }

    private Long expireSeconds(Cookie cookie) {
        return stringRedisTemplate.getExpire(SESSION_KEY_PREFIX + sessionId(cookie), TimeUnit.SECONDS);
    }

    /** Spring Session이 쓰는 직렬화(해시 키 문자열, 값 JDK 직렬화)로 세션 생성 시각 변경 */
    private void setCreationTime(Cookie cookie, Instant creationTime) {
        RedisTemplate<String, Object> redisTemplate = new RedisTemplate<>();
        redisTemplate.setConnectionFactory(stringRedisTemplate.getConnectionFactory());
        redisTemplate.setKeySerializer(new StringRedisSerializer());
        redisTemplate.setHashKeySerializer(new StringRedisSerializer());
        redisTemplate.afterPropertiesSet();
        redisTemplate
                .opsForHash()
                .put(SESSION_KEY_PREFIX + sessionId(cookie), CREATION_TIME_FIELD, creationTime.toEpochMilli());
    }
}
