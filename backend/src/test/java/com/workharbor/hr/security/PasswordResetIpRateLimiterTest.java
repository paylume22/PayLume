package com.workharbor.hr.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordResetIpRateLimiterTest {
    @Test
    void limitsForgotPasswordRequestsPerSourceIp() {
        PasswordResetIpRateLimiter limiter = new PasswordResetIpRateLimiter(true, 10, 900);

        for (int request = 0; request < 10; request++) {
            assertTrue(limiter.allow("192.0.2.10"));
        }

        assertFalse(limiter.allow("192.0.2.10"));
        assertTrue(limiter.allow("192.0.2.11"));
    }
}
