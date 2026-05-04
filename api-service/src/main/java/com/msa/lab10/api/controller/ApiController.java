package com.msa.lab10.api.controller;

import com.msa.lab10.api.entity.User;
import com.msa.lab10.api.service.ApiService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * REST controller for api-service.
 *
 * Endpoints:
 *   POST  /api/users              — create a user
 *   GET   /api/users/{id}         — retrieve a user
 *   GET   /api/auth/validate      — validate a token via auth-service
 *
 * TODO (Lab step): Add RequestIdFilter and wire X-Request-Id through every response.
 */
@RestController
@RequestMapping("/api")
public class ApiController {

    private static final Logger log = LoggerFactory.getLogger(ApiController.class);

    private final ApiService apiService;

    public ApiController(ApiService apiService) {
        this.apiService = apiService;
    }

    /**
     * Create a new user.
     *
     * Request body: { "username": "alice", "email": "alice@example.com" }
     */
    @PostMapping("/users")
    public ResponseEntity<?> createUser(@RequestBody CreateUserRequest request) {
        log.info("POST /api/users — username={}", request.username());
        try {
            User user = apiService.createUser(request.username(), request.email());
            return ResponseEntity.status(HttpStatus.CREATED).body(toDto(user));
        } catch (IllegalArgumentException e) {
            log.warn("User creation rejected: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            log.warn("Unexpected error during user creation: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Internal server error"));
        }
    }

    /**
     * Get a user by id.
     */
    @GetMapping("/users/{id}")
    public ResponseEntity<?> getUser(@PathVariable Long id) {
        log.info("GET /api/users/{}", id);
        try {
            User user = apiService.getUser(id);
            return ResponseEntity.ok(toDto(user));
        } catch (IllegalArgumentException e) {
            log.warn("User not found: id={}", id);
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            log.warn("Unexpected error fetching user {}: {}", id, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Internal server error"));
        }
    }

    /**
     * Validate a token by delegating to auth-service.
     *
     * Query param: token=<value>
     */
    @GetMapping("/auth/validate")
    public ResponseEntity<?> validateToken(@RequestParam("token") String token) {
        log.info("GET /api/auth/validate — delegating to auth-service");
        try {
            boolean valid = apiService.validateToken(token);
            return ResponseEntity.ok(Map.of("valid", valid));
        } catch (RuntimeException e) {
            log.warn("Token validation failed: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            log.warn("Unexpected error during token validation: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Internal server error"));
        }
    }

    // ---- helpers ----

    private UserDto toDto(User user) {
        return new UserDto(user.getId(), user.getUsername(), user.getEmail(), user.getCreatedAt().toString());
    }

    /** Inbound DTO for user creation. */
    public record CreateUserRequest(String username, String email) {}

    /** Outbound DTO for user responses. */
    public record UserDto(Long id, String username, String email, String createdAt) {}
}
