package com.ledgerpk.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/** Settings under "ledgerpk.jwt" in application.properties. */
@ConfigurationProperties("ledgerpk.jwt")
public record JwtProperties(String secret, Duration ttl) {

    public JwtProperties {
        // HS256 needs a key of at least 256 bits. Fail at startup, not at the first login.
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("ledgerpk.jwt.secret must be at least 32 bytes long");
        }
        if (ttl == null || ttl.isNegative() || ttl.isZero()) {
            throw new IllegalStateException("ledgerpk.jwt.ttl must be a positive duration, e.g. PT1H");
        }
    }

    public SecretKey secretKey() {
        return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }
}