package com.naturals.franchise.auth.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * Issues and validates JWT access tokens using jjwt 0.11.5.
 *
 * Token types (stored in the "type" claim):
 *   "access"            — fully authenticated; carries roles in "roles" claim.
 *   "MFA_PENDING"       — credential check passed, TOTP still required.
 *   "MFA_SETUP_REQUIRED"— credential check passed, role mandates MFA setup first.
 *
 * Claims in access tokens: sub, email, roles, jti, iss, type, iat, exp.
 * Pre-auth tokens carry sub, email, jti, iss, type, iat, exp (no roles).
 */
@Component
public class JwtTokenProvider {

    public static final String TYPE_ACCESS = "access";
    public static final String TYPE_MFA_PENDING = "MFA_PENDING";
    public static final String TYPE_MFA_SETUP_REQUIRED = "MFA_SETUP_REQUIRED";

    private static final int MFA_TOKEN_TTL_SECONDS = 600; // 10 minutes

    private final SecretKey signingKey;
    private final long accessTokenTtlSeconds;
    private final String issuer;

    public JwtTokenProvider(
            @Value("${app.security.jwt.signing-secret}") String secret,
            @Value("${app.security.jwt.access-token-ttl-seconds}") long accessTokenTtlSeconds,
            @Value("${app.security.jwt.issuer}") String issuer) {
        // Keys.hmacShaKeyFor throws if the secret is shorter than 256 bits
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTokenTtlSeconds = accessTokenTtlSeconds;
        this.issuer = issuer;
    }

    public String generateAccessToken(Long userId, String email, List<String> roles) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + accessTokenTtlSeconds * 1000L);
        return Jwts.builder()
                .setId(UUID.randomUUID().toString())
                .setIssuer(issuer)
                .setSubject(userId.toString())
                .claim("email", email)
                .claim("roles", roles)
                .claim("type", TYPE_ACCESS)
                .setIssuedAt(now)
                .setExpiration(expiry)
                .signWith(signingKey, SignatureAlgorithm.HS256)
                .compact();
    }

    public String generateMfaPendingToken(Long userId, String email) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + MFA_TOKEN_TTL_SECONDS * 1000L);
        return Jwts.builder()
                .setId(UUID.randomUUID().toString())
                .setIssuer(issuer)
                .setSubject(userId.toString())
                .claim("email", email)
                .claim("type", TYPE_MFA_PENDING)
                .setIssuedAt(now)
                .setExpiration(expiry)
                .signWith(signingKey, SignatureAlgorithm.HS256)
                .compact();
    }

    public String generateMfaSetupRequiredToken(Long userId, String email) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + MFA_TOKEN_TTL_SECONDS * 1000L);
        return Jwts.builder()
                .setId(UUID.randomUUID().toString())
                .setIssuer(issuer)
                .setSubject(userId.toString())
                .claim("email", email)
                .claim("type", TYPE_MFA_SETUP_REQUIRED)
                .setIssuedAt(now)
                .setExpiration(expiry)
                .signWith(signingKey, SignatureAlgorithm.HS256)
                .compact();
    }

    /**
     * Parses and validates the JWT. Throws JwtException on any failure
     * (expired, bad signature, malformed).
     */
    public Claims parseAndValidate(String token) throws JwtException {
        return Jwts.parserBuilder()
                .setSigningKey(signingKey)
                .requireIssuer(issuer)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    public long getAccessTokenTtlSeconds() { return accessTokenTtlSeconds; }

    public Long getUserId(Claims claims) {
        return Long.valueOf(claims.getSubject());
    }

    public String getEmail(Claims claims) {
        return claims.get("email", String.class);
    }

    public String getType(Claims claims) {
        return claims.get("type", String.class);
    }

    @SuppressWarnings("unchecked")
    public List<String> getRoles(Claims claims) {
        Object raw = claims.get("roles");
        if (raw instanceof List) {
            return (List<String>) raw;
        }
        return List.of();
    }
}
