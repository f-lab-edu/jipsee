package kr.jipsee.api.chat.service;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChatDailyLimiter {

    static final int DAILY_LIMIT = 20;
    private static final Duration KEY_TTL = Duration.ofHours(48);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.BASIC_ISO_DATE;

    private static final RedisScript<Long> RESTORE_SCRIPT = RedisScript.of(
            "if tonumber(redis.call('get', KEYS[1]) or '0') > 0 then return redis.call('decr', KEYS[1]) end return 0",
            Long.class);

    private final StringRedisTemplate redisTemplate;
    private final Clock clock;

    public Optional<String> tryConsume(long userId) {
        String key = key(userId);
        Long count = redisTemplate.opsForValue().increment(key);
        redisTemplate.expire(key, KEY_TTL);
        if (count != null && count > DAILY_LIMIT) {
            redisTemplate.opsForValue().decrement(key);
            return Optional.empty();
        }
        return Optional.of(key);
    }

    public void restore(String key) {
        redisTemplate.execute(RESTORE_SCRIPT, List.of(key));
    }

    public boolean isReached(long userId) {
        String value = redisTemplate.opsForValue().get(key(userId));
        return value != null && Long.parseLong(value) >= DAILY_LIMIT;
    }

    private String key(long userId) {
        return "chat:daily:" + userId + ":" + LocalDate.now(clock).format(DATE_FORMAT);
    }
}
