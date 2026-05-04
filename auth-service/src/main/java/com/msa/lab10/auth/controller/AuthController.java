package com.msa.lab10.auth.controller;

import com.msa.lab10.auth.entity.Token;
import com.msa.lab10.auth.service.AuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * REST controller for auth-service.
 *
 * Endpoints:
 *   POST  /api/tokens              — issue a token for a userId
 *   GET   /api/tokens/check        — check if a token is valid (Redis → Postgres)
 *
 * TODO (Lab step): Add RequestIdFilter and wire X-Request-Id through every response.
 */
@RestController
@RequestMapping("/api/tokens")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * Issue a new token.
     *
     * Request body: { "userId": 42 }
     */
    @PostMapping
    public ResponseEntity<?> issueToken(@RequestBody IssueTokenRequest request) {
        log.info("POST /api/tokens — issuing token for userId={}", request.userId());
        try {
            Token token = authService.issueToken(request.userId());
            return ResponseEntity.status(HttpStatus.CREATED).body(toDto(token));
        } catch (Exception e) {
            log.warn("Failed to issue token for userId={}: {}", request.userId(), e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Could not issue token"));
        }
    }

    /**
     * Check whether a token is valid.
     *
     * Query param: token=<value>
     * Returns 200 { "valid": true|false }
     */
    @GetMapping("/check")
    public ResponseEntity<?> checkToken(@RequestParam("token") String token) {
        log.info("GET /api/tokens/check — validating token");
        try {
            boolean valid = authService.checkToken(token);
            return ResponseEntity.ok(Map.of("valid", valid));
        } catch (RuntimeException e) {
            log.warn("Token check failed (store unavailable): {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            log.warn("Unexpected error during token check: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Internal server error"));
        }
    }

    // ---- helpers ----

    private TokenDto toDto(Token token) {
        return new TokenDto(
                token.getId(),
                token.getTokenValue(),
                token.getUserId(),
                token.getCreatedAt().toString(),
                token.getExpiresAt().toString()
        );
    }

    /** Inbound DTO for token issuance. */
    public record IssueTokenRequest(Long userId) {}

    /** Outbound DTO for token responses. */
    public record TokenDto(Long id, String tokenValue, Long userId, String createdAt, String expiresAt) {}
}
