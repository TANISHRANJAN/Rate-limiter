package com.ratelimiter;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;    
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.startsWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import com.ratelimiter.algorithm.AlgorithmFactory;
import com.ratelimiter.algorithm.AlgorithmResult;
import com.ratelimiter.algorithm.RateLimitAlgorithm;
import com.ratelimiter.exception.RuleNotFoundException;
import com.ratelimiter.model.RateLimitRequest;
import com.ratelimiter.model.RateLimitResponse;
import com.ratelimiter.model.entity.Client;
import com.ratelimiter.model.entity.RateLimitRule;
import com.ratelimiter.repository.RateLimitRuleRepository;
import com.ratelimiter.service.RateLimiterService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT) 
class RateLimiterServiceTest {

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private RateLimitRuleRepository ruleRepository;

    @Mock
    private AlgorithmFactory algorithmFactory;  

    @Mock
    private RateLimitAlgorithm mockAlgorithm;   
    @InjectMocks
    private RateLimiterService rateLimiterService;

    private RateLimitRule mockRule;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        Client fakeClient = new Client();
        fakeClient.setId(1L);
        fakeClient.setName("Test Client");
        fakeClient.setApiKey("test-api-key");
        fakeClient.setActive(true);
        fakeClient.setCreatedAt(LocalDateTime.now());

        mockRule = new RateLimitRule();
        mockRule.setId(1L);
        mockRule.setClient(fakeClient);
        mockRule.setEndpoint("/checkout");
        mockRule.setRequestLimit(10);
        mockRule.setWindowSizeSeconds(60);
        mockRule.setAlgorithm("FIXED_WINDOW");
        mockRule.setActive(true);
        mockRule.setCreatedAt(LocalDateTime.now());

        
        when(algorithmFactory.getAlgorithm(anyString())).thenReturn(mockAlgorithm);
    }

    private void simulateCacheMiss() {
        when(valueOperations.get(startsWith("rule_cache:"))).thenReturn(null);
        when(ruleRepository.findByClient_ApiKeyAndEndpointAndActiveTrue(anyString(), anyString()))
            .thenReturn(Optional.of(mockRule));
        doNothing().when(valueOperations)
            .set(anyString(), anyString(), anyLong(), any(TimeUnit.class));
    }

    @Test
    void shouldAllowRequestWhenAlgorithmAllows() {
        simulateCacheMiss();
        when(mockAlgorithm.execute(anyString(), anyString(), anyInt(), anyInt()))
            .thenReturn(AlgorithmResult.allowed(9));

        RateLimitRequest request = new RateLimitRequest("test-api-key", "/checkout");
        RateLimitResponse response = rateLimiterService.checkRateLimit(request);

        assertTrue(response.isAllowed());
        assertEquals(9, response.getRemaining());
        assertEquals("Request allowed", response.getMessage());
    }

    @Test
    void shouldBlockRequestWhenAlgorithmBlocks() {
        simulateCacheMiss();
        when(mockAlgorithm.execute(anyString(), anyString(), anyInt(), anyInt()))
            .thenReturn(AlgorithmResult.blocked(34));

        RateLimitRequest request = new RateLimitRequest("test-api-key", "/checkout");
        RateLimitResponse response = rateLimiterService.checkRateLimit(request);

        assertFalse(response.isAllowed());
        assertEquals(0, response.getRemaining());
        assertEquals(34, response.getRetryAfterSeconds());
    }

    @Test
    void shouldDelegateToCorrectAlgorithmFromRule() {
        mockRule.setAlgorithm("SLIDING_WINDOW");
        simulateCacheMiss();
        when(mockAlgorithm.execute(anyString(), anyString(), anyInt(), anyInt()))
            .thenReturn(AlgorithmResult.allowed(5));

        RateLimitRequest request = new RateLimitRequest("test-api-key", "/checkout");
        rateLimiterService.checkRateLimit(request);

        
        verify(algorithmFactory, times(1)).getAlgorithm("SLIDING_WINDOW");
    }

    @Test
    void shouldUseCachedRuleAndSkipDB() {
        String cachedJson =
            "{\"requestLimit\":10,\"windowSizeSeconds\":60,\"algorithm\":\"FIXED_WINDOW\"}";
        when(valueOperations.get(startsWith("rule_cache:"))).thenReturn(cachedJson);
        when(mockAlgorithm.execute(anyString(), anyString(), anyInt(), anyInt()))
            .thenReturn(AlgorithmResult.allowed(9));

        rateLimiterService.checkRateLimit(new RateLimitRequest("test-api-key", "/checkout"));

        verify(ruleRepository, never())
            .findByClient_ApiKeyAndEndpointAndActiveTrue(anyString(), anyString());
    }

    @Test
    void shouldThrowWhenNoRuleExists() {
        when(valueOperations.get(startsWith("rule_cache:"))).thenReturn(null);
        when(ruleRepository.findByClient_ApiKeyAndEndpointAndActiveTrue(anyString(), anyString()))
            .thenReturn(Optional.empty());

        assertThrows(RuleNotFoundException.class, () ->
            rateLimiterService.checkRateLimit(new RateLimitRequest("unknown", "/checkout"))
        );
    }
}