package com.klu.auth.controller;

import com.klu.auth.config.JwtUtil;
import com.klu.auth.dto.AuthResponse;
import com.klu.auth.dto.LoginRequest;
import com.klu.auth.entity.User;
import com.klu.auth.service.AuthService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtUtil jwtUtil;

    public AuthController(
            AuthService authService,
            JwtUtil jwtUtil) {

        this.authService = authService;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(
            @RequestBody User user) {

        try {

            User savedUser = authService.register(user);

            return ResponseEntity.ok(savedUser);

        } catch (IllegalArgumentException e) {

            return ResponseEntity.badRequest()
                    .body(e.getMessage());
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestBody LoginRequest request) {

        User user = authService.findByUsername(
                request.getUsername()
        );

        if (user == null ||
                !authService.checkPassword(
                        request.getPassword(),
                        user.getPassword()
                )) {

            return ResponseEntity.status(401)
                    .body("Invalid username or password");
        }

        String token = jwtUtil.generateToken(
                user.getUsername(),
                user.getRole()
        );

        AuthResponse response = new AuthResponse();

        response.setToken(token);
        response.setUsername(user.getUsername());
        response.setEmail(user.getEmail());
        response.setRole(user.getRole());
        response.setExpiresInMs(
                jwtUtil.getExpirationMs()
        );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/validate")
    public ResponseEntity<?> validate(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body("Missing or invalid Authorization header");
        }

        String token = authHeader.substring(7);

        try {
            String username = jwtUtil.extractUsername(token);
            String role = jwtUtil.extractClaim(token, claims -> claims.get("role", String.class));

            return ResponseEntity.ok(java.util.Map.of(
                    "valid", true,
                    "username", username,
                    "role", role != null ? role : "USER"
            ));
        } catch (Exception e) {
            return ResponseEntity.status(401).body("Invalid or expired token");
        }
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@RequestBody java.util.Map<String, String> request) {
        String email = request.get("email");
        if (email == null || email.isBlank()) {
            return ResponseEntity.badRequest().body("Email or Username is required");
        }

        User user = authService.findByEmail(email);
        if (user == null) {
            user = authService.findByUsername(email);
        }

        if (user == null) {
            return ResponseEntity.badRequest().body("No account found with specified email/username");
        }

        String resetToken = java.util.UUID.randomUUID().toString();
        return ResponseEntity.ok(java.util.Map.of(
                "message", "Password reset token generated successfully",
                "resetToken", resetToken,
                "email", user.getEmail() != null ? user.getEmail() : user.getUsername()
        ));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@RequestBody java.util.Map<String, String> request) {
        String email = request.get("email");
        String newPassword = request.get("newPassword");

        if (email == null || email.isBlank() || newPassword == null || newPassword.isBlank()) {
            return ResponseEntity.badRequest().body("Email/Username and newPassword are required");
        }

        try {
            authService.resetPassword(email, newPassword);
            return ResponseEntity.ok(java.util.Map.of(
                    "message", "Password reset successfully. You may now log in with your new password."
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}