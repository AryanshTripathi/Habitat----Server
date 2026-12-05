package com.habitat.server.security;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class LoginRateLimitFilterTest {
    private static final class MutableClock extends Clock {
        long now = 1_000_000;
        public java.time.ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(java.time.ZoneId z) { return this; }
        public Instant instant() { return Instant.ofEpochMilli(now); }
    }

    private int attempt(LoginRateLimitFilter filter, String ip, int upstreamStatus) throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("POST", "/auth/login");
        req.setRemoteAddr(ip);
        MockHttpServletResponse res = new MockHttpServletResponse();
        FilterChain chain = (rq, rs) -> ((MockHttpServletResponse) rs).setStatus(upstreamStatus);
        filter.doFilter(req, res, chain);
        return res.getStatus();
    }

    @Test
    void blocksAfterTooManyFailuresThenRecovers() throws Exception {
        MutableClock clock = new MutableClock();
        LoginRateLimitFilter filter = new LoginRateLimitFilter(3, 60_000, clock);
        for (int i = 0; i < 3; i++) assertThat(attempt(filter, "1.1.1.1", 401)).isEqualTo(401);
        assertThat(attempt(filter, "1.1.1.1", 200)).isEqualTo(429);
        assertThat(attempt(filter, "2.2.2.2", 200)).isEqualTo(200); // other clients unaffected
        clock.now += 61_000;
        assertThat(attempt(filter, "1.1.1.1", 200)).isEqualTo(200);
    }

    @Test
    void successfulLoginClearsTheFailureCount() throws Exception {
        LoginRateLimitFilter filter = new LoginRateLimitFilter(3, 60_000, new MutableClock());
        attempt(filter, "1.1.1.1", 401);
        attempt(filter, "1.1.1.1", 401);
        attempt(filter, "1.1.1.1", 200);
        attempt(filter, "1.1.1.1", 401);
        attempt(filter, "1.1.1.1", 401);
        assertThat(attempt(filter, "1.1.1.1", 200)).isEqualTo(200);
    }

    @Test
    void onlyGuardsLoginPosts() {
        LoginRateLimitFilter filter = new LoginRateLimitFilter(3, 60_000, new MutableClock());
        assertThat(filter.shouldNotFilter(new MockHttpServletRequest("GET", "/habits"))).isTrue();
        assertThat(filter.shouldNotFilter(new MockHttpServletRequest("POST", "/auth/login"))).isFalse();
    }
}
