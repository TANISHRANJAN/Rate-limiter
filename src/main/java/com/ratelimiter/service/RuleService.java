package com.ratelimiter.service;

import com.ratelimiter.exception.ClientNotFoundException;
import com.ratelimiter.exception.RuleNotFoundException;
import com.ratelimiter.model.dto.RuleRequest;
import com.ratelimiter.model.dto.RuleResponse;
import com.ratelimiter.model.entity.Client;
import com.ratelimiter.model.entity.RateLimitRule;
import com.ratelimiter.repository.ClientRepository;
import com.ratelimiter.repository.RateLimitRuleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class RuleService {

    @Autowired
    private RateLimitRuleRepository ruleRepository;

    @Autowired
    private ClientRepository clientRepository;

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    /*
     * Create a new rate limit rule for a client on a specific endpoint.
     */
    public RuleResponse createRule(RuleRequest request) {
        validateRuleRequest(request);

        Client client = clientRepository.findById(request.getClientId())
            .orElseThrow(() -> new ClientNotFoundException(
                "Client not found with id: " + request.getClientId()
            ));

        RateLimitRule rule = new RateLimitRule();
        rule.setClient(client);
        rule.setEndpoint(request.getEndpoint().trim());
        rule.setRequestLimit(request.getRequestLimit());
        rule.setWindowSizeSeconds(request.getWindowSizeSeconds());
        rule.setAlgorithm(
            request.getAlgorithm() != null ? request.getAlgorithm() : "FIXED_WINDOW"
        );

        RateLimitRule saved = ruleRepository.save(rule);
        return toResponse(saved);
    }

    /*
     * Update an existing rule.
     * After updating in DB, we delete the Redis cache for this rule
     * so the next request picks up the new values immediately.
     */
    public RuleResponse updateRule(Long ruleId, RuleRequest request) {
        validateRuleRequest(request);

        RateLimitRule rule = ruleRepository.findById(ruleId)
            .orElseThrow(() -> new RuleNotFoundException(
                "Rule not found with id: " + ruleId
            ));

        // Save old apiKey and endpoint before update (for cache invalidation)
        String oldApiKey = rule.getClient().getApiKey();
        String oldEndpoint = rule.getEndpoint();

        // Update fields
        rule.setEndpoint(request.getEndpoint().trim());
        rule.setRequestLimit(request.getRequestLimit());
        rule.setWindowSizeSeconds(request.getWindowSizeSeconds());
        if (request.getAlgorithm() != null) {
            rule.setAlgorithm(request.getAlgorithm());
        }

        RateLimitRule saved = ruleRepository.save(rule);

        // Invalidate Redis cache so the updated rule is used immediately
        // Without this, old cached values would be used for up to 5 minutes
        invalidateCache(oldApiKey, oldEndpoint);
        // Also invalidate with new endpoint in case it changed
        invalidateCache(rule.getClient().getApiKey(), rule.getEndpoint());

        return toResponse(saved);
    }

    /*
     * Get all rules for a specific client.
     */
    public List<RuleResponse> getRulesByClientId(Long clientId) {
        return ruleRepository.findByClient_Id(clientId)
            .stream()
            .map(this::toResponse)
            .collect(Collectors.toList());
    }

    /*
     * Get a single rule by ID.
     */
    public RuleResponse getRuleById(Long ruleId) {
        RateLimitRule rule = ruleRepository.findById(ruleId)
            .orElseThrow(() -> new RuleNotFoundException(
                "Rule not found with id: " + ruleId
            ));
        return toResponse(rule);
    }

    /*
     * Deactivate a rule (soft delete).
     * Also invalidates cache.
     */
    public void deactivateRule(Long ruleId) {
        RateLimitRule rule = ruleRepository.findById(ruleId)
            .orElseThrow(() -> new RuleNotFoundException(
                "Rule not found with id: " + ruleId
            ));
        rule.setActive(false);
        ruleRepository.save(rule);
        invalidateCache(rule.getClient().getApiKey(), rule.getEndpoint());
    }

    /*
     * Delete the Redis cache entry for a specific apiKey + endpoint combination.
     * Called after any rule update so stale cached values are cleared.
     */
    public void invalidateCache(String apiKey, String endpoint) {
        String cacheKey = "rule_cache:" + apiKey + ":" + endpoint;
        redisTemplate.delete(cacheKey);
    }

    private void validateRuleRequest(RuleRequest request) {
        if (request.getClientId() == null) {
            throw new IllegalArgumentException("clientId is required");
        }
        if (request.getEndpoint() == null || request.getEndpoint().isBlank()) {
            throw new IllegalArgumentException("endpoint is required");
        }
        if (request.getRequestLimit() <= 0) {
            throw new IllegalArgumentException("requestLimit must be greater than 0");
        }
        if (request.getWindowSizeSeconds() <= 0) {
            throw new IllegalArgumentException("windowSizeSeconds must be greater than 0");
        }
    }

    private RuleResponse toResponse(RateLimitRule rule) {
        return new RuleResponse(
            rule.getId(),
            rule.getClient().getId(),
            rule.getClient().getName(),
            rule.getEndpoint(),
            rule.getRequestLimit(),
            rule.getWindowSizeSeconds(),
            rule.getAlgorithm(),
            rule.isActive(),
            rule.getCreatedAt()
        );
    }
}