package com.ratelimiter.service;

import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ratelimiter.algorithm.AlgorithmFactory;
import com.ratelimiter.algorithm.AlgorithmResult;
import com.ratelimiter.exception.RuleNotFoundException;
import com.ratelimiter.model.RateLimitRequest;
import com.ratelimiter.model.RateLimitResponse;
import com.ratelimiter.model.dto.RuleCacheDto;
import com.ratelimiter.model.entity.RateLimitRule;
import com.ratelimiter.repository.RateLimitRuleRepository;

@Service
public class RateLimiterService {

    private static final Logger log = LoggerFactory.getLogger(RateLimiterService.class);

    private static final long RULE_CACHE_TTL_SECONDS = 300;

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    @Autowired
    private RateLimitRuleRepository ruleRepository;

    @Autowired
    private AlgorithmFactory algorithmFactory;   // ← NEW in Phase 3

    private final ObjectMapper objectMapper = new ObjectMapper();

    public RateLimitResponse checkRateLimit(RateLimitRequest request) {

        // Step 1: Get rule (from Redis cache or PostgreSQL)
        RuleCacheDto rule = getRuleFromCacheOrDB(request.getClientId(), request.getEndpoint());

        // Step 2: Get the algorithm for this rule
        // Factory picks FixedWindow, SlidingWindow, or TokenBucket based on rule.getAlgorithm()
        var algorithm = algorithmFactory.getAlgorithm(rule.getAlgorithm());

        // Step 3: Execute the algorithm — all logic is inside the algorithm class
        AlgorithmResult result = algorithm.execute(
            request.getClientId(),
            request.getEndpoint(),
            rule.getRequestLimit(),
            rule.getWindowSizeSeconds()
        );

        // Step 4: Build and return the response
        if (!result.isAllowed()) {
            log.debug("Request BLOCKED | client={} | endpoint={} | algorithm={}",
                request.getClientId(), request.getEndpoint(), rule.getAlgorithm());

            return new RateLimitResponse(
                false, 0,
                "Rate limit exceeded. Too many requests.",
                result.getRetryAfterSeconds()
            );
        }

        log.debug("Request ALLOWED | client={} | endpoint={} | remaining={}",
            request.getClientId(), request.getEndpoint(), result.getRemaining());

        return new RateLimitResponse(
            true,
            result.getRemaining(),
            "Request allowed",
            0
        );
    }

    /*
     * Rule lookup: Redis cache first, PostgreSQL fallback.
     * Same logic as Phase 2 — no changes here.
     */
    private RuleCacheDto getRuleFromCacheOrDB(String apiKey, String endpoint) {

        String cacheKey = "rule_cache:" + apiKey + ":" + endpoint;
        String cachedJson = redisTemplate.opsForValue().get(cacheKey);

        if (cachedJson != null) {
            try {
                log.debug("Cache HIT for rule: {}", cacheKey);
                return objectMapper.readValue(cachedJson, RuleCacheDto.class);
            } catch (JsonProcessingException e) {
                log.warn("Failed to parse cached rule, falling back to DB. Key: {}", cacheKey);
            }
        }

        log.debug("Cache MISS for rule: {}. Fetching from DB.", cacheKey);

        RateLimitRule rule = ruleRepository
            .findByClient_ApiKeyAndEndpointAndActiveTrue(apiKey, endpoint)
            .orElseThrow(() -> new RuleNotFoundException(
                "No active rule found for apiKey: " + apiKey + ", endpoint: " + endpoint
            ));

        RuleCacheDto cacheDto = new RuleCacheDto(
            rule.getRequestLimit(),
            rule.getWindowSizeSeconds(),
            rule.getAlgorithm()
        );

        try {
            String json = objectMapper.writeValueAsString(cacheDto);
            redisTemplate.opsForValue().set(cacheKey, json, RULE_CACHE_TTL_SECONDS, TimeUnit.SECONDS);
        } catch (JsonProcessingException e) {
            log.warn("Failed to cache rule for key: {}", cacheKey);
        }

        return cacheDto;
    }
}