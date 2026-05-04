package com.msa.lab10.api.service;

import com.msa.lab10.api.client.AuthClient;
import com.msa.lab10.api.entity.User;
import com.msa.lab10.api.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class ApiService {

    private static final Logger log = LoggerFactory.getLogger(ApiService.class);

    private final UserRepository userRepository;
    private final AuthClient authClient;

    public ApiService(UserRepository userRepository, AuthClient authClient) {
        this.userRepository = userRepository;
        this.authClient = authClient;
    }

    /**
     * Creates and persists a new user.
     *
     * @param username the desired username
     * @param email    the user's email address
     * @return the saved User entity
     * @throws IllegalArgumentException if username or email is already taken
     */
    public User createUser(String username, String email) {
        if (userRepository.existsByUsername(username)) {
            throw new IllegalArgumentException("Username already taken: " + username);
        }
        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email already registered: " + email);
        }

        User user = new User(username, email, LocalDateTime.now());
        User saved = userRepository.save(user);
        log.info("User created: id={}, username={}", saved.getId(), saved.getUsername());
        return saved;
    }

    /**
     * Retrieves a user by id.
     *
     * @param id the user id
     * @return the User entity
     * @throws IllegalArgumentException if no user with that id exists
     */
    public User getUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + id));
    }

    /**
     * Delegates token validation to auth-service via Feign.
     *
     * @param token the token string to validate
     * @return true if auth-service reports the token as valid
     */
    public boolean validateToken(String token) {
        log.info("Forwarding token validation request to auth-service for token prefix={}",
                token.length() > 8 ? token.substring(0, 8) + "..." : "***");
        try {
            boolean valid = authClient.checkToken(token);
            log.info("Token validation result from auth-service: valid={}", valid);
            return valid;
        } catch (Exception e) {
            log.warn("Failed to reach auth-service for token validation: {}", e.getMessage(), e);
            throw new RuntimeException("Auth service unavailable", e);
        }
    }
}
