package com.mindease.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/** Settings under "mindease.*" in application.yml (all overridable with environment variables). */
@ConfigurationProperties(prefix = "mindease")
public record AppProperties(
        /** HMAC secret for login tokens, at least 32 characters. */
        String jwtSecret,
        long tokenTtlHours,
        /** Base64 AES-256 key for encrypting health data at rest. */
        String encryptionKey,
        /** Emails that get PLATFORM_ADMIN on sign-up. */
        List<String> platformAdminEmails,
        /** Minimum group size before any org-level number is shown to HR. */
        int minGroupSize,
        boolean seedDemoData,
        Ai ai
) {
    public record Ai(String provider, String model) {}
}
