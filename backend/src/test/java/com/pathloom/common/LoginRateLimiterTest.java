package com.pathloom.common;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LoginRateLimiterTest {

    private MutableClock clock;
    private LoginRateLimiter limiter;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        limiter = new LoginRateLimiter(clock);
    }

    @Test
    void blocksAfterFiveFailures() {
        for (int i = 0; i < 5; i++) {
            limiter.recordFailure("demo");
        }

        BizException ex = assertThrows(BizException.class, () -> limiter.check("demo"));

        assertEquals(429, ex.getCode());
    }

    @Test
    void resetClearsFailures() {
        for (int i = 0; i < 5; i++) {
            limiter.recordFailure("demo");
        }

        limiter.reset("demo");

        assertDoesNotThrow(() -> limiter.check("demo"));
    }

    @Test
    void allowsAgainAfterWindowExpires() {
        for (int i = 0; i < 5; i++) {
            limiter.recordFailure("demo");
        }
        clock.advance(Duration.ofMinutes(6));

        assertDoesNotThrow(() -> limiter.check("demo"));
    }

    @Test
    void treatsUsernamesCaseInsensitively() {
        for (int i = 0; i < 5; i++) {
            limiter.recordFailure("Demo");
        }

        assertThrows(BizException.class, () -> limiter.check("demo"));
    }

    private static final class MutableClock extends Clock {

        private Instant now;

        private MutableClock(Instant now) {
            this.now = now;
        }

        private void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
