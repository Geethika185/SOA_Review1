package com.klu.auth.util;

import com.klu.auth.config.JwtUtil;
import io.jsonwebtoken.JwtException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private static final String SECRET = "ecoclean-waste-management-jwt-secret-key-2026-must-be-32-bytes-min";

    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret", SECRET);
        ReflectionTestUtils.setField(jwtUtil, "expiration", 3_600_000L);
    }

    @Test
    void generatedToken_carriesUsernameAndRole() {
        String token = jwtUtil.generateToken("ravi", "DRIVER");

        String username = jwtUtil.extractUsername(token);
        String role = jwtUtil.extractClaim(token, claims -> claims.get("role", String.class));

        assertEquals("ravi", username);
        assertEquals("DRIVER", role);
        assertTrue(jwtUtil.extractExpiration(token).after(new Date()));
    }

    @Test
    void extractors_returnSubjectAndRole() {
        String token = jwtUtil.generateToken("admin1", "ADMIN");

        assertEquals("admin1", jwtUtil.extractUsername(token));
        assertEquals("ADMIN", jwtUtil.extractClaim(token, claims -> claims.get("role", String.class)));
    }

    @Test
    void tamperedToken_isRejected() {
        String token = jwtUtil.generateToken("ravi", "USER");
        String tampered = token.substring(0, token.length() - 3) + "abc";

        assertThrows(JwtException.class, () -> jwtUtil.extractUsername(tampered));
    }

    @Test
    void tokenSignedWithDifferentSecret_isRejected() {
        String token = jwtUtil.generateToken("ravi", "USER");

        JwtUtil other = new JwtUtil();
        ReflectionTestUtils.setField(other, "secret", "another-secret-key-value-at-least-32-bytes-long!!!");
        ReflectionTestUtils.setField(other, "expiration", 3_600_000L);

        assertThrows(JwtException.class, () -> other.extractUsername(token));
    }

    @Test
    void expiredToken_isRejected() {
        ReflectionTestUtils.setField(jwtUtil, "expiration", -1000L); // already expired
        String token = jwtUtil.generateToken("ravi", "USER");

        assertThrows(JwtException.class, () -> jwtUtil.extractUsername(token));
    }
}
