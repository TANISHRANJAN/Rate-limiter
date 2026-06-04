package com.ratelimiter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.argThat;
import org.mockito.InjectMocks;                   
import org.mockito.Mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import com.ratelimiter.algorithm.AlgorithmResult;
import com.ratelimiter.algorithm.TokenBucketAlgorithm;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)        
class TokenBucketAlgorithmTest {

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @InjectMocks
    private TokenBucketAlgorithm tokenBucketAlgorithm;

    @Test
    void shouldAllowRequestWhenTokensAvailable() {
        when(redisTemplate.execute(any(DefaultRedisScript.class), anyList(), any()))
            .thenReturn(9L);

        AlgorithmResult result = tokenBucketAlgorithm.execute("client_A", "/api", 10, 60);

        assertTrue(result.isAllowed());
        assertEquals(9, result.getRemaining());
    }

    @Test
    void shouldBlockRequestWhenBucketIsEmpty() {
        when(redisTemplate.execute(any(DefaultRedisScript.class), anyList(), any()))
            .thenReturn(-1L);

        AlgorithmResult result = tokenBucketAlgorithm.execute("client_A", "/api", 10, 60);

        assertFalse(result.isAllowed());
        assertTrue(result.getRetryAfterSeconds() >= 1);
    }

    @Test
    void shouldUseOneSingleKey() {
        when(redisTemplate.execute(any(DefaultRedisScript.class), anyList(), any()))
            .thenReturn(5L);

        tokenBucketAlgorithm.execute("client_A", "/api", 10, 60);

        verify(redisTemplate, times(1)).execute(
            any(DefaultRedisScript.class),
            argThat(keys -> keys.size() == 1),
            any()
        );
    }

    @Test
    void shouldUseTbPrefixInKey() {
        when(redisTemplate.execute(any(DefaultRedisScript.class), anyList(), any()))
            .thenReturn(5L);

        tokenBucketAlgorithm.execute("client_A", "/api", 10, 60);

        verify(redisTemplate, times(1)).execute(
            any(DefaultRedisScript.class),
            argThat(keys -> keys.get(0).toString().contains(":tb:")),
            any()
        );
    }

    @Test
    void shouldCalculateRetryAfterBasedOnRefillRate() {
        when(redisTemplate.execute(any(DefaultRedisScript.class), anyList(), any()))
            .thenReturn(-1L);

        AlgorithmResult result = tokenBucketAlgorithm.execute("client_A", "/api", 10, 60);

        assertTrue(result.getRetryAfterSeconds() >= 1);
        assertTrue(result.getRetryAfterSeconds() <= 60);
    }
}