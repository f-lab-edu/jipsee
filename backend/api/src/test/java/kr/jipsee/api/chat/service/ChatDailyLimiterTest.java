package kr.jipsee.api.chat.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.spy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import kr.jipsee.RedisTestcontainersConfiguration;
import kr.jipsee.global.TimeZones;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnectionAutoConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;

@SpringBootTest(classes = ChatDailyLimiterTest.RedisOnly.class)
@Import(RedisTestcontainersConfiguration.class)
class ChatDailyLimiterTest {

    @ImportAutoConfiguration({DataRedisAutoConfiguration.class, ServiceConnectionAutoConfiguration.class})
    static class RedisOnly {}

    @Autowired
    StringRedisTemplate redisTemplate;

    @BeforeEach
    void flush() {
        redisTemplate.delete(redisTemplate.keys("chat:daily:*"));
    }

    private ChatDailyLimiter limiterAt(String instant) {
        return new ChatDailyLimiter(redisTemplate, Clock.fixed(Instant.parse(instant), TimeZones.SEOUL));
    }

    @Test
    @DisplayName("20회까지 차감하고 21번째는 값이 없으며 카운터가 20으로 유지됨")
    void 스무_회까지_차감하고_21번째는_값이_없으며_카운터가_20으로_유지됨() {
        ChatDailyLimiter limiter = limiterAt("2026-12-03T05:00:00Z");

        for (int i = 0; i < 20; i++) {
            assertThat(limiter.tryConsume(1L)).isPresent();
        }
        Optional<String> twentyFirst = limiter.tryConsume(1L);

        assertThat(twentyFirst).isEmpty();
        assertThat(redisTemplate.opsForValue().get("chat:daily:1:20261203")).isEqualTo("20");
    }

    @Test
    @DisplayName("키에 48시간 만료를 설정함")
    void 키에_48시간_만료를_설정함() {
        limiterAt("2026-12-03T05:00:00Z").tryConsume(1L);

        Long seconds = redisTemplate.getExpire("chat:daily:1:20261203");

        assertThat(seconds).isBetween(48L * 3600 - 5, 48L * 3600);
    }

    @Test
    @DisplayName("만료 설정 명령이 따로 실패해도 만료 없는 카운터가 남지 않음")
    void 만료_설정_명령이_따로_실패해도_만료_없는_카운터가_남지_않음() {
        StringRedisTemplate failing = spy(redisTemplate);
        doThrow(new RedisConnectionFailureException("연결 실패")).when(failing).expire(anyString(), any(Duration.class));

        new ChatDailyLimiter(failing, Clock.fixed(Instant.parse("2026-12-03T05:00:00Z"), TimeZones.SEOUL))
                .tryConsume(1L);

        assertThat(redisTemplate.getExpire("chat:daily:1:20261203")).isPositive();
    }

    @Test
    @DisplayName("한국 시간 자정이 지나면 새 키로 다시 차감할 수 있음")
    void 한국_시간_자정이_지나면_새_키로_다시_차감할_수_있음() {
        ChatDailyLimiter beforeMidnight = limiterAt("2026-12-03T14:59:59Z");
        ChatDailyLimiter afterMidnight = limiterAt("2026-12-03T15:00:00Z");
        for (int i = 0; i < 20; i++) {
            beforeMidnight.tryConsume(1L);
        }

        assertThat(beforeMidnight.tryConsume(1L)).isEmpty();
        assertThat(afterMidnight.tryConsume(1L)).contains("chat:daily:1:20261204");
    }

    @Test
    @DisplayName("복구는 차감 때 반환한 키를 1 줄이고 자정을 넘겨도 차감한 날짜의 키에 적용됨")
    void 복구는_차감한_날짜의_키를_1_줄임() {
        String key = limiterAt("2026-12-03T14:59:59Z").tryConsume(1L).orElseThrow();
        ChatDailyLimiter afterMidnight = limiterAt("2026-12-03T15:00:01Z");
        afterMidnight.tryConsume(1L);

        afterMidnight.restore(key);

        assertThat(redisTemplate.opsForValue().get("chat:daily:1:20261203")).isEqualTo("0");
        assertThat(redisTemplate.opsForValue().get("chat:daily:1:20261204")).isEqualTo("1");
    }

    @Test
    @DisplayName("키가 없으면 복구가 키를 만들지 않음")
    void 키가_없으면_복구가_키를_만들지_않음() {
        ChatDailyLimiter limiter = limiterAt("2026-12-03T05:00:00Z");
        String key = limiter.tryConsume(1L).orElseThrow();
        redisTemplate.delete(key);

        limiter.restore(key);

        assertThat(redisTemplate.hasKey(key)).isFalse();
    }

    @Test
    @DisplayName("오늘 질문 수가 19회이면 한도 미도달, 20회이면 도달이고 조회는 카운터를 바꾸지 않음")
    void 오늘_질문_수가_19회이면_한도_미도달_20회이면_도달() {
        ChatDailyLimiter limiter = limiterAt("2026-12-03T05:00:00Z");
        for (int i = 0; i < 19; i++) {
            limiter.tryConsume(1L);
        }
        boolean at19 = limiter.isReached(1L);
        limiter.tryConsume(1L);
        boolean at20 = limiter.isReached(1L);

        assertThat(at19).isFalse();
        assertThat(at20).isTrue();
        assertThat(redisTemplate.opsForValue().get("chat:daily:1:20261203")).isEqualTo("20");
        assertThat(limiter.isReached(2L)).isFalse();
    }

    @Test
    @DisplayName("동시 요청 50건이어도 차감 성공은 20건을 넘지 않음")
    void 동시_요청_50건이어도_차감_성공은_20건을_넘지_않음() {
        ChatDailyLimiter limiter = limiterAt("2026-12-03T05:00:00Z");
        try (ExecutorService executor = Executors.newFixedThreadPool(50)) {
            long succeeded = IntStream.range(0, 50)
                    .mapToObj(i -> CompletableFuture.supplyAsync(() -> limiter.tryConsume(1L), executor))
                    .map(CompletableFuture::join)
                    .filter(Optional::isPresent)
                    .count();

            assertThat(succeeded).isEqualTo(20);
        }
        assertThat(redisTemplate.opsForValue().get("chat:daily:1:20261203")).isEqualTo("20");
    }
}
