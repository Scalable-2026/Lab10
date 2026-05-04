package com.msa.lab10.auth.service;

import com.msa.lab10.auth.entity.Token;
import com.msa.lab10.auth.repository.TokenRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    /** Redis key prefix for cached tokens. */
    private static final String CACHE_PREFIX = "token:";

    /** Default token lifetime in hours. */
    private static final long TOKEN_TTL_HOURS = 24;

    private final TokenRepository tokenRepository;
    private final StringRedisTemplate redisTemplate;

    public AuthService(TokenRepository tokenRepository, StringRedisTemplate redisTemplate) {
        this.tokenRepository = tokenRepository;
        this.redisTemplate = redisTemplate;
    }

    /**
     * Issues a new token for the given userId.
     * The token is saved to Postgres and cached in Redis.
     *
     * @param userId the user for whom the token is issued
     * @return the persisted Token entity
     */
    public Token issueToken(Long userId) {
        String tokenValue = UUID.randomUUID().toString();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiresAt = now.plusHours(TOKEN_TTL_HOURS);

        Token token = new Token(tokenValue, userId, now, expiresAt);
        Token saved = tokenRepository.save(token);
        log.info("Token issued: userId={}, tokenId={}", userId, saved.getId());

        try {
            redisTemplate.opsForValue().set(
                    CACHE_PREFIX + tokenValue,
                    String.valueOf(userId),
                    TOKEN_TTL_HOURS,
                    TimeUnit.HOURS
            );
            log.info("Token cached in Redis: userId={}", userId);
        } catch (Exception e) {
            log.warn("Failed to cache token in Redis (token still persisted in Postgres): {}", e.getMessage(), e);
        }

        return saved;
    }

    /**
     * Checks whether a token is valid.
     *
     * Strategy: Redis first (cache hit) → Postgres fallback (cache miss).
     * A token is valid if it exists and has not expired.
     *
     * TODO (Lab step): Add a Micrometer counter here to track cache hits and misses.
     *   Example:
     *     counterRegistry.counter("auth.token.check", "result", "hit").increment();
     *     counterRegistry.counter("auth.token.check", "result", "miss").increment();
     *
     * @param tokenValue the token string to validate
     * @return true if the token is valid and not expired
     */
    public boolean checkToken(String tokenValue) {
        // --- Redis lookup ---
        try {
            String cached = redisTemplate.opsForValue().get(CACHE_PREFIX + tokenValue);
            if (cached != null) {
                log.info("Token check — cache HIT for token prefix={}",
                        tokenValue.length() > 8 ? tokenValue.substring(0, 8) + "..." : "***");
                return true;
            }
            log.info("Token check — cache MISS, falling back to Postgres");
        } catch (Exception e) {
            log.warn("Redis lookup failed, falling back to Postgres: {}", e.getMessage(), e);
        }

        // --- Postgres fallback ---
        try {
            Optional<Token> tokenOpt = tokenRepository.findByTokenValue(tokenValue);
            if (tokenOpt.isEmpty()) {
                log.info("Token check — not found in Postgres: invalid");
                return false;
            }
            Token token = tokenOpt.get();
            boolean notExpired = token.getExpiresAt().isAfter(LocalDateTime.now());
            log.info("Token check — Postgres result: exists=true, notExpired={}", notExpired);

            if (notExpired) {
                // Repopulate the cache so the next check is a hit
                try {
                    long remainingSeconds = java.time.Duration.between(
                            LocalDateTime.now(), token.getExpiresAt()).toSeconds();
                    if (remainingSeconds > 0) {
                        redisTemplate.opsForValue().set(
                                CACHE_PREFIX + tokenValue,
                                String.valueOf(token.getUserId()),
                                remainingSeconds,
                                TimeUnit.SECONDS
                        );
                        log.info("Token re-cached in Redis after Postgres fallback");
                    }
                } catch (Exception e) {
                    log.warn("Failed to re-cache token in Redis after Postgres fallback: {}", e.getMessage(), e);
                }
            }

            return notExpired;
        } catch (Exception e) {
            log.warn("Postgres token lookup failed: {}", e.getMessage(), e);
            throw new RuntimeException("Token store unavailable", e);
        }
    }
}
