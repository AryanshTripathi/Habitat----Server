package com.habitat.server.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    // 32+ chars, matching the minimum HS256 key length the real config also requires.
    private static final String SECRET = "test-only-secret-key-at-least-32-bytes-long";

    private final JwtService jwtService = new JwtService(SECRET, 60_000);

    @Test
    void generateToken_thenExtractUserId_roundTrips() {
        String token = jwtService.generateToken(42L, "user@example.com");

        assertThat(jwtService.isValid(token)).isTrue();
        assertThat(jwtService.extractUserId(token)).isEqualTo(42L);
    }

    @Test
    void isValid_garbageToken_returnsFalse() {
        assertThat(jwtService.isValid("not-a-real-token")).isFalse();
    }

    @Test
    void isValid_tokenSignedWithADifferentSecret_returnsFalse() {
        JwtService otherService = new JwtService("a-completely-different-secret-key-32-bytes!", 60_000);
        String token = otherService.generateToken(1L, "user@example.com");

        assertThat(jwtService.isValid(token)).isFalse();
    }

    @Test
    void isValid_expiredToken_returnsFalse() throws InterruptedException {
        JwtService shortLived = new JwtService(SECRET, 1);
        String token = shortLived.generateToken(1L, "user@example.com");

        Thread.sleep(20);

        assertThat(shortLived.isValid(token)).isFalse();
    }
}
