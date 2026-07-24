package com.hotel_management.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/* Utility for JWT token generation and validation using jjwt 0.12.x */
@Component
public class JwtUtil {

    private final SecretKey signingKey;
    private final long expirationMs;

    public JwtUtil(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expiration}") long expirationMs) {
        /* Derive HMAC-SHA key from the configured secret string */
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
    }

    /* Generate a signed JWT containing the username as subject and role as a claim */
    public String generateToken(String username, String role) {
        Date now = new Date();
        return Jwts.builder()
                .subject(username)
                .claim("role", role)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expirationMs))
                .signWith(signingKey)
                .compact();
    }

    /* Extract all claims; throws if the token is expired or tampered with */
    public Claims extractClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /* Convenience: pull the username (subject) from the token */
    public String extractUsername(String token) {
        return extractClaims(token).getSubject();
    }

    /* Convenience: pull the role claim from the token */
    public String extractRole(String token) {
        return extractClaims(token).get("role", String.class);
    }

    /* Check if the token is structurally valid and not expired */
    public boolean isTokenValid(String token) {
        try {
            extractClaims(token);
            return true;
        } catch (Exception e) {
            /* Signature mismatch, expiry, malformed — all treated as invalid */
            return false;
        }
    }
}
