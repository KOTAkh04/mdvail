package com.mindease.security;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Slows down password guessing: after {@value #MAX_FAILURES} failed logins for the same account
 * or the same IP within the window, further attempts are refused until the window passes.
 * In-memory, so it resets on restart and is per instance; move to Redis when running several instances.
 */
@Component
public class LoginThrottle {
    static final int MAX_FAILURES = 5;
    static final int MAX_FAILURES_PER_IP = 20;
    static final Duration WINDOW = Duration.ofMinutes(15);

    private record Window(Instant start, int failures) {}

    private final Map<String, Window> byKey = new ConcurrentHashMap<>();

    public boolean isBlocked(String email, String ip) {
        return failures("e:" + email) >= MAX_FAILURES || failures("ip:" + ip) >= MAX_FAILURES_PER_IP;
    }

    public void recordFailure(String email, String ip) {
        bump("e:" + email);
        bump("ip:" + ip);
        if (byKey.size() > 100_000) byKey.entrySet().removeIf(e -> expired(e.getValue()));
    }

    public void recordSuccess(String email) {
        byKey.remove("e:" + email);
    }

    private int failures(String key) {
        Window w = byKey.get(key);
        return w == null || expired(w) ? 0 : w.failures();
    }

    private void bump(String key) {
        byKey.compute(key, (k, w) -> w == null || expired(w) ? new Window(Instant.now(), 1) : new Window(w.start(), w.failures() + 1));
    }

    private static boolean expired(Window w) {
        return w.start().plus(WINDOW).isBefore(Instant.now());
    }
}
