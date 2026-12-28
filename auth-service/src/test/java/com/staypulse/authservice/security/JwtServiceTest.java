package com.staypulse.authservice.security;

import com.staypulse.authservice.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String TEST_BASE64_SECRET =
            Base64.getEncoder().encodeToString(
                    "staypulse-unit-test-secret-key-at-least-32-bytes-long!".getBytes(StandardCharsets.UTF_8)
            );

    private User sampleUser() {
        User user = new User();
        user.setId(42L);
        user.setName("Asha Rao");
        user.setEmail("asha@example.com");
        user.setPhone("9876543210");
        user.setRole("CUSTOMER");
        return user;
    }

    @Test
    void generatesAndValidatesSignedToken() {
        JwtService jwtService = new JwtService(TEST_BASE64_SECRET, 60_000L);
        User user = sampleUser();

        String token = jwtService.generateToken(user);
        Claims claims = jwtService.extractAllClaims(token);

        assertEquals("asha@example.com", claims.getSubject());
        assertEquals(42, ((Number) claims.get("uid")).intValue());
        assertEquals("CUSTOMER", claims.get("role"));
        assertNotNull(claims.getIssuedAt());
        assertNotNull(claims.getExpiration());
        assertTrue(claims.getExpiration().after(claims.getIssuedAt()));
        assertEquals(60L, jwtService.getExpirationSeconds());
    }

    @Test
    void rejectsExpiredToken() throws InterruptedException {
        JwtService jwtService = new JwtService(TEST_BASE64_SECRET, 10L);
        String token = jwtService.generateToken(sampleUser());

        Thread.sleep(50L);

        assertThrows(ExpiredJwtException.class, () -> jwtService.extractAllClaims(token));
    }

    @Test
    void rejectsTokenSignedWithDifferentSecret() {
        String otherSecret = Base64.getEncoder().encodeToString(
                "different-signing-key-with-more-than-32-bytes-length!".getBytes(StandardCharsets.UTF_8)
        );
        JwtService issuer = new JwtService(TEST_BASE64_SECRET, 60_000L);
        JwtService verifier = new JwtService(otherSecret, 60_000L);

        String token = issuer.generateToken(sampleUser());

        assertThrows(JwtException.class, () -> verifier.extractAllClaims(token));
    }

    @Test
    void rejectsBlankOrShortSecret() {
        assertThrows(IllegalStateException.class, () -> new JwtService("   ", 60_000L));
        assertThrows(IllegalStateException.class, () -> new JwtService("too-short-secret", 60_000L));
    }

    @Test
    void rejectsNonPositiveExpiration() {
        assertThrows(IllegalStateException.class, () -> new JwtService(TEST_BASE64_SECRET, 0L));
    }

    @Test
    void supportsRawHighEntropySecret() {
        String rawSecret = "raw-secret-string-that-is-longer-than-32-bytes-for-hs256";
        JwtService jwtService = new JwtService(rawSecret, 60_000L);
        String token = jwtService.generateToken(sampleUser());
        assertEquals("asha@example.com", jwtService.extractEmail(token));
    }
}
