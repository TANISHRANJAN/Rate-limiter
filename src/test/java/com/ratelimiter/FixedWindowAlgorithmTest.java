package com.ratelimiter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import com.ratelimiter.algorithm.AlgorithmResult;
import com.ratelimiter.algorithm.FixedWindowAlgorithm;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT) 
class FixedWindowAlgorithmTest {

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @InjectMocks
    private FixedWindowAlgorithm fixedWindowAlgorithm;

    // ─────────────────────────────────────────────
    @Test
    void shouldAllowRequestWhenUnderLimit() {
        
        when(redisTemplate.execute(any(DefaultRedisScript.class), anyList(), any()))
            .thenReturn(7L);

        AlgorithmResult result = fixedWindowAlgorithm.execute("client_A", "/checkout", 10, 60);

        assertTrue(result.isAllowed());
        assertEquals(7, result.getRemaining());
        assertEquals(0, result.getRetryAfterSeconds());
    }

    // ─────────────────────────────────────────────
    @Test
    void shouldAllowRequestWithZeroRemaining() {
    when(redisTemplate.execute(any(DefaultRedisScript.class), anyList(), any()))
            .thenReturn(0L);

        AlgorithmResult result = fixedWindowAlgorithm.execute("client_A", "/checkout", 10, 60);

        assertTrue(result.isAllowed());
        assertEquals(0, result.getRemaining());
    }

    // ─────────────────────────────────────────────
    @Test
    void shouldBlockRequestWhenOverLimit() {
       
        when(redisTemplate.execute(any(DefaultRedisScript.class), anyList(), any()))
            .thenReturn(-1L);

        AlgorithmResult result = fixedWindowAlgorithm.execute("client_A", "/checkout", 10, 60);

        assertFalse(result.isAllowed());
        assertEquals(0, result.getRemaining());
        assertTrue(result.getRetryAfterSeconds() > 0);
    }

    // ─────────────────────────────────────────────
    @Test
    void shouldBlockWhenRedisReturnsNull() {
        when(redisTemplate.execute(any(DefaultRedisScript.class), anyList(), any()))
            .thenReturn(null);

        AlgorithmResult result = fixedWindowAlgorithm.execute("client_A", "/checkout", 10, 60);

        assertFalse(result.isAllowed());
    }
}