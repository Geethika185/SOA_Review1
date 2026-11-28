package com.klu.api_gateway.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Global gateway filter:
 * 1. Skips public endpoints (login, register, docs, actuator, favicon).
 * 2. Requires a valid, non-expired JWT signed with the shared secret.
 * 3. Enforces role-based access for write operations.
 * 4. Propagates identity to downstream services via X-Auth-User / X-Auth-Role headers.
 */
@Component
public class JwtAuthFilter implements GlobalFilter, Ordered {

    /** Endpoints reachable without a token. */
    private static final List<String> PUBLIC_PATHS = List.of(
            "/auth/login",
            "/auth/register",
            "/auth/forgot-password",
            "/auth/reset-password",
            "/actuator",
            "/favicon.ico");

    private final SecretKey secretKey;

    public JwtAuthFilter(@Value("${jwt.secret}") String secret) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();

        if (isPublic(path)) {
            return chain.filter(exchange);
        }

        String authHeader = exchange.getRequest().getHeaders().getFirst("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return unauthorized(exchange, "Missing or malformed Authorization header");
        }

        Claims claims;
        try {
            claims = Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(authHeader.substring(7))
                    .getPayload();
        } catch (io.jsonwebtoken.JwtException | IllegalArgumentException e) {
            return unauthorized(exchange, "Invalid or expired token");
        }

        String username = claims.getSubject();
        String role = claims.get("role", String.class);

        if (!isAllowed(path, exchange.getRequest().getMethod().name(), role)) {
            return forbidden(exchange, "Access denied for role " + role);
        }

        ServerHttpRequest mutated = exchange.getRequest().mutate()
                .header("X-Auth-User", username)
                .header("X-Auth-Role", role == null ? "" : role)
                .build();

        return chain.filter(exchange.mutate().request(mutated).build());
    }

    private boolean isPublic(String path) {
        return PUBLIC_PATHS.stream().anyMatch(path::startsWith);
    }

    /**
     * Role policy:
     * - everyone authenticated may read (GET/HEAD)
     * - ADMIN may write everywhere
     * - USER may file reports (citizen complaints)
     * - DRIVER may update collections (pickup status)
     */
    private boolean isAllowed(String path, String method, String role) {
        boolean isRead = "GET".equals(method) || "HEAD".equals(method);
        if (isRead) {
            return true;
        }
        if ("ADMIN".equalsIgnoreCase(role)) {
            return true;
        }
        boolean isWrite = "POST".equals(method) || "PUT".equals(method) || "DELETE".equals(method) || "PATCH".equals(method);
        if (!isWrite) {
            return false;
        }
        return (path.startsWith("/api/reports") && "USER".equalsIgnoreCase(role))
                || (path.startsWith("/api/bins") && "USER".equalsIgnoreCase(role))
                || (path.startsWith("/api/collections") && ("DRIVER".equalsIgnoreCase(role) || "USER".equalsIgnoreCase(role)));
    }

    private Mono<Void> forbidden(ServerWebExchange exchange, String message) {
        exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
        exchange.getResponse().getHeaders().add("Content-Type", "application/json");
        byte[] bytes = ("{\"message\": \"" + message + "\"}").getBytes(StandardCharsets.UTF_8);
        return exchange.getResponse().writeWith(
                Mono.just(exchange.getResponse().bufferFactory().wrap(bytes)));
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String message) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        exchange.getResponse().getHeaders().add("Content-Type", "application/json");
        byte[] bytes = ("{\"message\": \"" + message + "\"}").getBytes(StandardCharsets.UTF_8);
        return exchange.getResponse().writeWith(
                Mono.just(exchange.getResponse().bufferFactory().wrap(bytes)));
    }

    @Override
    public int getOrder() {
        return -100; // run before routing
    }
}
