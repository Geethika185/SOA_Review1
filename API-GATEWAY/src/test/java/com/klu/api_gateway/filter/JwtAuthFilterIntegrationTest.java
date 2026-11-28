package com.klu.api_gateway.filter;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.reactive.server.WebTestClient;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@SpringBootTest
class JwtAuthFilterIntegrationTest {

    private static final String SECRET = "ecoclean-waste-management-jwt-secret-key-2026-must-be-32-bytes-min";

    @Autowired
    private org.springframework.context.ApplicationContext context;

    private WebTestClient webTestClient;

    private SecretKey key;

    @BeforeEach
    void setUp() {
        key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        webTestClient = WebTestClient.bindToApplicationContext(context)
                .configureClient()
                .responseTimeout(java.time.Duration.ofSeconds(10))
                .build();
    }

    private String tokenFor(String username, String role) {
        return Jwts.builder()
                .subject(username)
                .claim("role", role)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3_600_000L))
                .signWith(key)
                .compact();
    }

    @Test
    void publicLoginPath_isReachableWithoutToken() {
        // No auth service is running in tests, so the request fails AFTER the filter
        // with 5xx - the important assertion is that it is NOT rejected with 401/403.
        webTestClient.post().uri("/auth/login")
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .bodyValue("{\"username\":\"x\",\"password\":\"y\"}")
                .exchange()
                .expectStatus().value(status -> org.junit.jupiter.api.Assertions.assertTrue(status >= 500));
    }

    @Test
    void protectedPath_withoutToken_returns401() {
        webTestClient.get().uri("/api/bins")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void protectedPath_withGarbageToken_returns401() {
        webTestClient.get().uri("/api/bins")
                .header("Authorization", "Bearer garbage.token.value")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void protectedPath_withValidToken_passesFilter() {
        // Valid token: filter passes, request then fails routing (no services up) with 5xx.
        webTestClient.get().uri("/api/bins")
                .header("Authorization", "Bearer " + tokenFor("admin1", "ADMIN"))
                .exchange()
                .expectStatus().value(status -> org.junit.jupiter.api.Assertions.assertTrue(status >= 500));
    }

    @Test
    void userRole_cannotWriteToCollections() {
        // USER role POSTing to collections is forbidden before routing is attempted.
        webTestClient.post().uri("/api/collections?binCode=BIN-1&collectorName=x")
                .header("Authorization", "Bearer " + tokenFor("citizen", "USER"))
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void driverRole_canWriteToCollections() {
        // DRIVER is allowed to POST collections; failure must come from routing (5xx), not 403.
        webTestClient.post().uri("/api/collections?binCode=BIN-1&collectorName=x")
                .header("Authorization", "Bearer " + tokenFor("driver1", "DRIVER"))
                .exchange()
                .expectStatus().value(status -> org.junit.jupiter.api.Assertions.assertTrue(status >= 500));
    }
}
