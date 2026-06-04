package com.ratelimiter;

import com.ratelimiter.exception.ClientNotFoundException;
import com.ratelimiter.exception.RuleNotFoundException;
import com.ratelimiter.model.dto.RuleRequest;
import com.ratelimiter.model.dto.RuleResponse;
import com.ratelimiter.model.entity.Client;
import com.ratelimiter.model.entity.RateLimitRule;
import com.ratelimiter.repository.ClientRepository;
import com.ratelimiter.repository.RateLimitRuleRepository;
import com.ratelimiter.service.RuleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RuleServiceTest {

    @Mock
    private RateLimitRuleRepository ruleRepository;

    @Mock
    private ClientRepository clientRepository;

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @InjectMocks
    private RuleService ruleService;

    private Client fakeClient;

    @BeforeEach
    void setUp() {
        fakeClient = new Client();
        fakeClient.setId(1L);
        fakeClient.setName("Test App");
        fakeClient.setApiKey("test-api-key");
        fakeClient.setActive(true);
        fakeClient.setCreatedAt(LocalDateTime.now());
    }

    // ─────────────────────────────────────────────
    @Test
    void shouldCreateRuleSuccessfully() {
        when(clientRepository.findById(1L)).thenReturn(Optional.of(fakeClient));

        RateLimitRule saved = new RateLimitRule();
        saved.setId(1L);
        saved.setClient(fakeClient);
        saved.setEndpoint("/checkout");
        saved.setRequestLimit(5);
        saved.setWindowSizeSeconds(30);
        saved.setAlgorithm("FIXED_WINDOW");
        saved.setActive(true);
        saved.setCreatedAt(LocalDateTime.now());

        when(ruleRepository.save(any(RateLimitRule.class))).thenReturn(saved);

        RuleRequest request = new RuleRequest(1L, "/checkout", 5, 30, "FIXED_WINDOW");
        RuleResponse response = ruleService.createRule(request);

        assertEquals("/checkout", response.getEndpoint());
        assertEquals(5, response.getRequestLimit());
        assertEquals(30, response.getWindowSizeSeconds());
    }

    // ─────────────────────────────────────────────
    @Test
    void shouldThrowWhenClientNotFoundForRule() {
        when(clientRepository.findById(99L)).thenReturn(Optional.empty());

        RuleRequest request = new RuleRequest(99L, "/checkout", 5, 30, "FIXED_WINDOW");

        assertThrows(ClientNotFoundException.class, () ->
            ruleService.createRule(request)
        );
    }

    // ─────────────────────────────────────────────
    @Test
    void shouldInvalidateCacheWhenRuleUpdated() {
        RateLimitRule existingRule = new RateLimitRule();
        existingRule.setId(1L);
        existingRule.setClient(fakeClient);
        existingRule.setEndpoint("/checkout");
        existingRule.setRequestLimit(5);
        existingRule.setWindowSizeSeconds(30);
        existingRule.setAlgorithm("FIXED_WINDOW");
        existingRule.setActive(true);

        when(ruleRepository.findById(1L)).thenReturn(Optional.of(existingRule));
        when(ruleRepository.save(any())).thenReturn(existingRule);
        when(redisTemplate.delete(anyString())).thenReturn(true);

        RuleRequest update = new RuleRequest(1L, "/checkout", 20, 60, "FIXED_WINDOW");
        ruleService.updateRule(1L, update);

        // Cache should be invalidated after update
        verify(redisTemplate, atLeastOnce()).delete(anyString());
    }

    // ─────────────────────────────────────────────
    @Test
    void shouldThrowWhenUpdatingNonExistentRule() {
        when(ruleRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RuleNotFoundException.class, () ->
            ruleService.updateRule(99L, new RuleRequest(1L, "/checkout", 5, 30, null))
        );
    }

    // ─────────────────────────────────────────────
    @Test
    void shouldThrowWhenRequestLimitIsZero() {
        RuleRequest request = new RuleRequest(1L, "/checkout", 0, 30, null);

        assertThrows(IllegalArgumentException.class, () ->
            ruleService.createRule(request)
        );
    }

    // ─────────────────────────────────────────────
    @Test
    void shouldDefaultAlgorithmToFixedWindowWhenNull() {
        when(clientRepository.findById(1L)).thenReturn(Optional.of(fakeClient));

        RateLimitRule saved = new RateLimitRule();
        saved.setId(1L);
        saved.setClient(fakeClient);
        saved.setEndpoint("/search");
        saved.setRequestLimit(100);
        saved.setWindowSizeSeconds(60);
        saved.setAlgorithm("FIXED_WINDOW");  // default
        saved.setActive(true);
        saved.setCreatedAt(LocalDateTime.now());

        when(ruleRepository.save(any())).thenReturn(saved);

        // Pass null algorithm
        RuleRequest request = new RuleRequest(1L, "/search", 100, 60, null);
        RuleResponse response = ruleService.createRule(request);

        assertEquals("FIXED_WINDOW", response.getAlgorithm());
    }
}