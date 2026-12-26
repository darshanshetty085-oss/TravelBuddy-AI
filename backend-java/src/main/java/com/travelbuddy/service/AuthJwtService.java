package com.travelbuddy.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

/**
 * Lightweight HMAC-SHA256 JWT token generator and validator using JDK standard crypto.
 */
@Service
public class AuthJwtService {

    private static final Logger log = LoggerFactory.getLogger(AuthJwtService.class);
    private static final Base64.Encoder B64_URL_ENC = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder B64_URL_DEC = Base64.getUrlDecoder();

    private final ObjectMapper objectMapper;
    private final byte[] secretBytes;
    private final long ttlSeconds;

    public AuthJwtService(
            ObjectMapper objectMapper,
            @Value("${app.jwt.secret:}") String secret,
            @Value("${app.jwt.ttl-seconds:86400}") long ttlSeconds) {
        this.objectMapper = objectMapper;
        byte[] configured = (secret == null ? "" : secret).getBytes(StandardCharsets.UTF_8);
        if (configured.length < 32) {
            byte[] generated = new byte[32];
            new SecureRandom().nextBytes(generated);
            this.secretBytes = generated;
            log.warn("APP_JWT_SECRET is not set or too short; using a random JWT secret for this run. Set APP_JWT_SECRET in production.");
        } else {
            this.secretBytes = configured;
        }
        this.ttlSeconds = ttlSeconds;
    }

    public String issueToken(int userId, String name, String email) {
        return issueToken(userId, name, email, "USER");
    }

    public String issueToken(int userId, String name, String email, String role) {
        try {
            String headerJson = objectMapper.writeValueAsString(Map.of("alg", "HS256", "typ", "JWT"));
            long now = Instant.now().getEpochSecond();
            String payloadJson = objectMapper.writeValueAsString(Map.of(
                "sub", String.valueOf(userId),
                "name", name,
                "email", email,
                "role", role,
                "iat", now,
                "exp", now + ttlSeconds
            ));
            String headerB64 = B64_URL_ENC.encodeToString(headerJson.getBytes(StandardCharsets.UTF_8));
            String payloadB64 = B64_URL_ENC.encodeToString(payloadJson.getBytes(StandardCharsets.UTF_8));
            String signingInput = headerB64 + "." + payloadB64;
            String signature = sign(signingInput);
            return signingInput + "." + signature;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to sign JWT token", e);
        }
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> verifyToken(String token) {
        if (token == null || token.isBlank()) return null;
        String[] parts = token.split("\\.");
        if (parts.length != 3) return null;
        try {
            String signingInput = parts[0] + "." + parts[1];
            String expectedSig = sign(signingInput);
            if (!MessageDigest.isEqual(
                expectedSig.getBytes(StandardCharsets.UTF_8),
                parts[2].getBytes(StandardCharsets.UTF_8))) {
                return null;
            }
            byte[] payloadBytes = B64_URL_DEC.decode(parts[1]);
            Map<String, Object> claims = objectMapper.readValue(payloadBytes, Map.class);
            long exp = claims.get("exp") instanceof Number n ? n.longValue() : 0L;
            if (Instant.now().getEpochSecond() > exp) {
                return null;
            }
            return claims;
        } catch (Exception e) {
            return null;
        }
    }

    private String sign(String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secretBytes, "HmacSHA256"));
        return B64_URL_ENC.encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }
}
