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
import com.ratelimiter.algorithm.SlidingWindowAlgorithm;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)       
class SlidingWindowAlgorithmTest {

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @InjectMocks
    private SlidingWindowAlgorithm slidingWindowAlgorithm;

    @Test
    void shouldAllowRequestWhenUnderWeightedLimit() {
        when(redisTemplate.execute(any(DefaultRedisScript.class), anyList(), any()))
            .thenReturn(5L);

        AlgorithmResult result = slidingWindowAlgorithm.execute("client_A", "/search", 10, 60);

        assertTrue(result.isAllowed());
        assertEquals(5, result.getRemaining());
    }

    @Test
    void shouldBlockRequestWhenWeightedCountExceedsLimit() {
        when(redisTemplate.execute(any(DefaultRedisScript.class), anyList(), any()))
            .thenReturn(-1L);

        AlgorithmResult result = slidingWindowAlgorithm.execute("client_A", "/search", 10, 60);

        assertFalse(result.isAllowed());
        assertTrue(result.getRetryAfterSeconds() > 0);
    }

    @Test
    void shouldPassTwoKeysToLuaScript() {
        when(redisTemplate.execute(any(DefaultRedisScript.class), anyList(), any()))
            .thenReturn(9L);

        slidingWindowAlgorithm.execute("client_A", "/search", 10, 60);

        verify(redisTemplate, times(1)).execute(
            any(DefaultRedisScript.class),
            argThat(keys -> keys.size() == 2),
            any()
        );
    }

    @Test
    void shouldUseSwPrefixInKeys() {
        when(redisTemplate.execute(any(DefaultRedisScript.class), anyList(), any()))
            .thenReturn(9L);

        slidingWindowAlgorithm.execute("client_A", "/search", 10, 60);

        verify(redisTemplate, times(1)).execute(
            any(DefaultRedisScript.class),
            argThat(keys -> keys.get(0).toString().contains(":sw:")),
            any()
        );
    }
}