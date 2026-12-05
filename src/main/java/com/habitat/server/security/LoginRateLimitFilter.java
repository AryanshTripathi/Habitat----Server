package com.habitat.server.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Clock;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Slows down password guessing: after {@code max-failures} failed sign-ins from one client address inside the
 * window, further /auth/login attempts get 429 until the oldest failure ages out. In-memory, so it is per
 * instance - enough for a single Render service; move it to a shared store if the API is ever scaled out.
 */
@Component
public class LoginRateLimitFilter extends OncePerRequestFilter {
    private final int maxFailures;
    private final long windowMillis;
    private final Clock clock;
    private final Map<String, Deque<Long>> failures = new ConcurrentHashMap<>();

    @Autowired
    public LoginRateLimitFilter(
        @Value("${habitat.auth.max-failed-logins:10}") int maxFailures,
        @Value("${habitat.auth.failed-login-window-seconds:900}") long windowSeconds
    ) {
        this(maxFailures, windowSeconds * 1000, Clock.systemUTC());
    }

    LoginRateLimitFilter(int maxFailures, long windowMillis, Clock clock) {
        this.maxFailures = maxFailures;
        this.windowMillis = windowMillis;
        this.clock = clock;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !("POST".equals(request.getMethod()) && "/auth/login".equals(request.getRequestURI()));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
        throws ServletException, IOException {
        String client = request.getRemoteAddr();
        if (isBlocked(client)) {
            response.setStatus(429);
            response.setHeader("Retry-After", String.valueOf(windowMillis / 1000));
            response.setContentType("application/json");
            response.getWriter().write("{\"status\":429,\"error\":\"Too Many Requests\",\"message\":\"Too many failed sign-in attempts. Try again later.\"}");
            return;
        }
        chain.doFilter(request, response);
        if (response.getStatus() == HttpServletResponse.SC_UNAUTHORIZED) {
            recordFailure(client);
        } else if (response.getStatus() < 400) {
            failures.remove(client);
        }
    }

    private boolean isBlocked(String client) {
        Deque<Long> times = failures.get(client);
        if (times == null) return false;
        synchronized (times) {
            prune(times);
            return times.size() >= maxFailures;
        }
    }

    private void recordFailure(String client) {
        Deque<Long> times = failures.computeIfAbsent(client, k -> new ArrayDeque<>());
        synchronized (times) {
            prune(times);
            times.addLast(clock.millis());
        }
    }

    private void prune(Deque<Long> times) {
        long cutoff = clock.millis() - windowMillis;
        while (!times.isEmpty() && times.peekFirst() < cutoff) times.pollFirst();
    }
}
