package com.paylume.hr;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
class PasswordResetIpRateLimiter {
    private static final int MAX_REQUESTS = 10;
    private static final long WINDOW_NANOS = Duration.ofMinutes(15).toNanos();
    private static final int CLEANUP_THRESHOLD = 10_000;

    private record Window(long startedAtNanos, int requests) {}

    private final boolean enabled;
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

    PasswordResetIpRateLimiter(@Value("${app.security.password-reset.ip-rate-limit.enabled:true}") boolean enabled) {
        this.enabled = enabled;
    }

    boolean allow(String remoteAddress) {
        if (!enabled) return true;
        String address = remoteAddress == null || remoteAddress.isBlank() ? "unknown" : remoteAddress;
        long now = System.nanoTime();
        Window current = windows.compute(address, (key, previous) -> previous == null
                || now - previous.startedAtNanos() >= WINDOW_NANOS
                ? new Window(now, 1)
                : new Window(previous.startedAtNanos(), previous.requests() + 1));

        if (windows.size() > CLEANUP_THRESHOLD) {
            windows.entrySet().removeIf(entry -> now - entry.getValue().startedAtNanos() >= WINDOW_NANOS);
        }
        return current.requests() <= MAX_REQUESTS;
    }
}
