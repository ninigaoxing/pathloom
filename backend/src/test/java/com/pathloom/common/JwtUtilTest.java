package com.pathloom.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * JWT 是最外层安全边界：签发/解析必须闭环，篡改与短密钥必须被拒绝。
 */
class JwtUtilTest {

    private static final String SECRET = "pathloom-test-secret-key-at-least-32-bytes";

    @Test
    void issueAndParseRoundTrip() {
        JwtUtil jwt = new JwtUtil(SECRET, 2);

        String token = jwt.issue(42L, "demo");

        assertEquals(42L, jwt.parseUserId(token));
    }

    @Test
    void tamperedOrMalformedTokenIsRejected() {
        JwtUtil jwt = new JwtUtil(SECRET, 2);

        String token = jwt.issue(1L, "demo");

        assertNull(jwt.parseUserId(token + "x"));
        assertNull(jwt.parseUserId("not-a-jwt"));
    }

    @Test
    void shortSecretIsRejectedAtStartup() {
        assertThrows(IllegalStateException.class, () -> new JwtUtil("too-short", 1));
    }
}
