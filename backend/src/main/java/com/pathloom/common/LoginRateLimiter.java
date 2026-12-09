package com.pathloom.common;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 登录失败限流：同一用户名 5 分钟内最多 5 次失败，成功后清零。
 * 内存实现，单机足够；多实例部署时可替换为 Redis。
 */
@Component
public class LoginRateLimiter {

    static final int MAX_ATTEMPTS = 5;
    static final Duration WINDOW = Duration.ofMinutes(5);

    private final Clock clock;
    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();

    public LoginRateLimiter() {
        this(Clock.systemUTC());
    }

    LoginRateLimiter(Clock clock) {
        this.clock = clock;
    }

    public synchronized void check(String username) {
        String key = key(username);
        Attempt attempt = attempts.get(key);
        if (attempt == null) {
            return;
        }
        Duration elapsed = Duration.between(attempt.firstAt, clock.instant());
        if (elapsed.compareTo(WINDOW) >= 0) {
            attempts.remove(key);
            return;
        }
        if (attempt.count >= MAX_ATTEMPTS) {
            long minutes = WINDOW.minus(elapsed).toMinutes() + 1;
            throw new BizException(429, "登录尝试过于频繁，请 " + minutes + " 分钟后再试");
        }
    }

    public synchronized void recordFailure(String username) {
        String key = key(username);
        Instant now = clock.instant();
        attempts.compute(key, (ignored, old) -> {
            if (old == null || Duration.between(old.firstAt, now).compareTo(WINDOW) >= 0) {
                return new Attempt(now, 1);
            }
            return new Attempt(old.firstAt, old.count + 1);
        });
    }

    public synchronized void reset(String username) {
        attempts.remove(key(username));
    }

    private static String key(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }

    private static final class Attempt {
        private final Instant firstAt;
        private final int count;

        private Attempt(Instant firstAt, int count) {
            this.firstAt = firstAt;
            this.count = count;
        }
    }
}
