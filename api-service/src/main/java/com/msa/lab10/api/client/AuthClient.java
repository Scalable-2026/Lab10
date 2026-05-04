package com.msa.lab10.api.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Feign client for auth-service.
 * The URL is read from application.yml (auth-service.url).
 *
 * TODO (Lab step): Add a request interceptor here to propagate X-Request-Id headers.
 */
@FeignClient(name = "auth-service", url = "${auth-service.url}")
public interface AuthClient {

    /**
     * Calls GET /api/tokens/check?token=xxx on auth-service.
     *
     * @param token the token value to validate
     * @return true if the token is valid and not expired
     */
    @GetMapping("/api/tokens/check")
    boolean checkToken(@RequestParam("token") String token);
}
