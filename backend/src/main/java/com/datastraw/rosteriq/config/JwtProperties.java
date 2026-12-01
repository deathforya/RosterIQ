package com.datastraw.rosteriq.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "security.jwt")
public record JwtProperties(String secret, long expirationMs) {

    @Override public String toString() { return "JwtProperties[redacted]"; }

    public JwtProperties {
        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException("security.jwt.secret must be configured");
        }
        if (expirationMs <= 0) {
            throw new IllegalArgumentException("security.jwt.expiration-ms must be positive");
        }
    }
}
