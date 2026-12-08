package kr.jipsee.api.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.StringRedisSerializer;

class SessionAbsoluteExpiryFilterTest extends LoginIntegrationTestSupport {

    private static final String CREATION_TIME_FIELD = "creationTime";

    @Test
    @DisplayName("생성 14일이 지난 세션으로 요청하면 401을 반환함")
    void 생성_14일이_지난_세션으로_요청하면_401을_반환함() throws Exception {
        // given
        Cookie cookie = sessionCookie(login("/me", "google-sub-expired"));
        setCreationTime(cookie, Instant.now().minus(Duration.ofDays(14)));

        // when
        int status = mockMvc.perform(get("/users/me").cookie(cookie))
                .andReturn()
                .getResponse()
                .getStatus();

        // then
        assertThat(status).isEqualTo(401);
    }

    @Test
    @DisplayName("생성 1일이 지난 세션으로 요청하면 저장소의 남은 만료가 13일 이하임")
    void 생성_1일이_지난_세션으로_요청하면_저장소의_남은_만료가_13일_이하임() throws Exception {
        // given
        Cookie cookie = sessionCookie(login("/me", "google-sub-one-day"));
        setCreationTime(cookie, Instant.now().minus(Duration.ofDays(1)));

        // when
        mockMvc.perform(get("/users/me").cookie(cookie));

        // then
        Long expireSeconds = stringRedisTemplate.getExpire(SESSION_KEY_PREFIX + sessionId(cookie), TimeUnit.SECONDS);
        assertThat(expireSeconds)
                .isPositive()
                .isLessThanOrEqualTo(Duration.ofDays(13).toSeconds());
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
