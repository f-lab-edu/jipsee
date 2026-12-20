package kr.jipsee.api.chat.service;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChatDailyLimiter {

    static final int DAILY_LIMIT = 20;
    private static final Duration KEY_TTL = Duration.ofHours(48);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.BASIC_ISO_DATE;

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
        redisTemplate.opsForValue().decrement(key);
    }

    public boolean isReached(long userId) {
        String value = redisTemplate.opsForValue().get(key(userId));
        return value != null && Long.parseLong(value) >= DAILY_LIMIT;
    }

    private String key(long userId) {
        return "chat:daily:" + userId + ":" + LocalDate.now(clock).format(DATE_FORMAT);
    }
}
