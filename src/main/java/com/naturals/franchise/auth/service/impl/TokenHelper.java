package com.naturals.franchise.auth.service.impl;

import com.naturals.franchise.auth.entity.UserActionToken;
import com.naturals.franchise.auth.enums.TokenType;
import com.naturals.franchise.auth.repository.UserActionTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Shared helper for generating and hashing opaque tokens (activation,
 * password-reset, and refresh). All raw token values are 256-bit random
 * values; only their SHA-256 hex digest is ever persisted.
 */
@Component
public class TokenHelper {

    private final UserActionTokenRepository actionTokenRepository;
    private final long activationTtlHours;
    private final long resetTtlHours;

    public TokenHelper(
            UserActionTokenRepository actionTokenRepository,
            @Value("${app.security.tokens.activation-ttl-hours}") long activationTtlHours,
            @Value("${app.security.tokens.reset-ttl-hours}") long resetTtlHours) {
        this.actionTokenRepository = actionTokenRepository;
        this.activationTtlHours = activationTtlHours;
        this.resetTtlHours = resetTtlHours;
    }

    public String createActionToken(Long userId, TokenType type) {
        String rawToken = generateRaw();
        long ttlHours = (type == TokenType.ACTIVATION) ? activationTtlHours : resetTtlHours;

        UserActionToken token = new UserActionToken();
        token.setUserId(userId);
        token.setTokenHash(sha256Hex(rawToken));
        token.setTokenType(type);
        token.setExpiresAt(LocalDateTime.now(ZoneOffset.UTC).plusHours(ttlHours));
        token.setUsed(false);
        actionTokenRepository.save(token);

        return rawToken;
    }

    /** Generates a 256-bit cryptographically random token, URL-safe Base64-encoded. */
    public static String generateRaw() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** SHA-256 of the UTF-8 token string, returned as lowercase hex. */
    public static String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable — JRE is broken", e);
        }
    }
}
