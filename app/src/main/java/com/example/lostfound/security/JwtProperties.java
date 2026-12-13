package com.example.lostfound.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import javax.crypto.spec.SecretKeySpec;
import static java.nio.charset.StandardCharsets.UTF_8;

@ConfigurationProperties("app.jwt")
public record JwtProperties(String secret, String issuer) {
    public JwtProperties {
        if (secret == null || secret.getBytes(UTF_8).length < 32) {
            throw new IllegalArgumentException("app.jwt.secret must contain at least 32 UTF-8 bytes");
        }
        if (issuer == null || issuer.isBlank()) {
            throw new IllegalArgumentException("JWT issuer is required");
        }
    }

    SecretKeySpec key() {
        return new SecretKeySpec(secret.getBytes(UTF_8), "HmacSHA256");
    }
}
