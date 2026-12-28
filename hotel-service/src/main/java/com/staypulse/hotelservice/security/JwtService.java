package com.staypulse.hotelservice.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.io.DecodingException;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

@Service
public class JwtService {

    private static final int MIN_KEY_BYTES = 32;
    private static final Set<String> ALLOWED_ROLES = Set.of("CUSTOMER", "MANAGER", "ADMIN");

    private final SecretKey signingKey;

    public JwtService(@Value("${app.jwt.secret}") String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("JWT_SECRET must be configured.");
        }
        byte[] keyBytes = decodeKeyBytes(secret.trim());
        if (keyBytes.length < MIN_KEY_BYTES) {
            throw new IllegalStateException("JWT_SECRET must be at least 256 bits (32 bytes).");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    private byte[] decodeKeyBytes(String secret) {
        try {
            byte[] decoded = Decoders.BASE64.decode(secret);
            if (decoded.length >= MIN_KEY_BYTES) {
                return decoded;
            }
        } catch (DecodingException | IllegalArgumentException ignored) {
            // Fall through to UTF-8 bytes
        }
        return secret.getBytes(StandardCharsets.UTF_8);
    }

    public JwtPrincipal parsePrincipal(String token) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(signingKey)
                .build()
                .parseClaimsJws(token)
                .getBody();

        String email = claims.getSubject();
        Object uidObj = claims.get("uid");
        Object roleObj = claims.get("role");

        if (email == null || email.isBlank() || uidObj == null || roleObj == null) {
            throw new IllegalArgumentException("Token missing required claims");
        }

        Long userId = ((Number) uidObj).longValue();
        String role = roleObj.toString().trim().toUpperCase(Locale.ROOT);
        if (!ALLOWED_ROLES.contains(role)) {
            throw new IllegalArgumentException("Token contains unsupported role");
        }
        return new JwtPrincipal(userId, email.trim().toLowerCase(Locale.ROOT), role);
    }
}
