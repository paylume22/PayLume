package com.workharbor.hr.security;

import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
class PasswordResetIpRateLimiter {
    private static final int CLEANUP_THRESHOLD = 10_000;

    private record Window(long startedAtNanos, int requests) {}

    private final boolean enabled;
    private final int maxRequests;
    private final long windowNanos;
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

    PasswordResetIpRateLimiter(@Value("${app.security.password-reset.ip-rate-limit.enabled:true}") boolean enabled,
                               @Value("${app.security.password-reset.ip-rate-limit.max-requests:10}") int maxRequests,
                               @Value("${app.security.password-reset.ip-rate-limit.window-seconds:900}") long windowSeconds) {
        this.enabled = enabled;
        this.maxRequests = Math.max(1, maxRequests);
        this.windowNanos = java.util.concurrent.TimeUnit.SECONDS.toNanos(Math.max(1, windowSeconds));
    }

    boolean allow(String remoteAddress) {
        if (!enabled) return true;
        String address = remoteAddress == null || remoteAddress.isBlank() ? "unknown" : remoteAddress;
        long now = System.nanoTime();
        Window current = windows.compute(address, (key, previous) -> previous == null
                || now - previous.startedAtNanos() >= windowNanos
                ? new Window(now, 1)
                : new Window(previous.startedAtNanos(), previous.requests() + 1));

        if (windows.size() > CLEANUP_THRESHOLD) {
            windows.entrySet().removeIf(entry -> now - entry.getValue().startedAtNanos() >= windowNanos);
        }
        return current.requests() <= maxRequests;
    }
}
