package com.ratelimiter.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ratelimiter.model.RateLimitRequest;
import com.ratelimiter.model.RateLimitResponse;
import com.ratelimiter.service.RateLimiterService;

@RestController
@RequestMapping("/api/ratelimit")
public class RateLimiterController {

    @Autowired
    private RateLimiterService rateLimiterService;

    
    @Value("${INSTANCE_ID:local-instance}")
    private String instanceId;

    @PostMapping("/check")
    public ResponseEntity<RateLimitResponse> checkRateLimit(@RequestBody RateLimitRequest request) {

        if (request.getClientId() == null || request.getClientId().isBlank()) {
            return ResponseEntity.badRequest().body(
                new RateLimitResponse(false, 0, "clientId is required", 0)
            );
        }

        if (request.getEndpoint() == null || request.getEndpoint().isBlank()) {
            return ResponseEntity.badRequest().body(
                new RateLimitResponse(false, 0, "endpoint is required", 0)
            );
        }

        RateLimitResponse response = rateLimiterService.checkRateLimit(request);

        
        response.setInstanceId(instanceId);

        if (!response.isAllowed()) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(response);
        }

        return ResponseEntity.ok(response);
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Rate Limiter running on instance: " + instanceId);
    }
}