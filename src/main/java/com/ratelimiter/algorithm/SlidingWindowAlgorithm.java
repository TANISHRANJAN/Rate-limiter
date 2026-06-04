package com.ratelimiter.algorithm;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;


@Component("SLIDING_WINDOW")
public class SlidingWindowAlgorithm implements RateLimitAlgorithm {

    private static final Logger log = LoggerFactory.getLogger(SlidingWindowAlgorithm.class);

    
    private static final String LUA_SCRIPT =
        "local limit = tonumber(ARGV[1]) " +
        "local windowSeconds = tonumber(ARGV[2]) " +
        "local fraction = tonumber(ARGV[3]) " +
        "local prevCount = tonumber(redis.call('GET', KEYS[2])) or 0 " +
        "local currentCount = tonumber(redis.call('GET', KEYS[1])) or 0 " +
        "local weighted = math.floor(prevCount * (1 - fraction)) + currentCount " +
        "if weighted >= limit then " +
        "  return -1 " +
        "end " +
        "local newCount = redis.call('INCR', KEYS[1]) " +
        "if newCount == 1 then " +
        "  redis.call('EXPIRE', KEYS[1], windowSeconds * 2) " +
        "end " +
        "local remaining = limit - weighted - 1 " +
        "if remaining < 0 then remaining = 0 end " +
        "return remaining";

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    private final DefaultRedisScript<Long> script;

    public SlidingWindowAlgorithm() {
        script = new DefaultRedisScript<>();
        script.setScriptText(LUA_SCRIPT);
        script.setResultType(Long.class);
    }

    @Override
    public AlgorithmResult execute(String clientId, String endpoint, int limit, int windowSeconds) {
        long windowMs = windowSeconds * 1000L;
        long now = System.currentTimeMillis();

        
        long currentWindow = now / windowMs;
        long previousWindow = currentWindow - 1;

        
        double elapsedFraction = (double)(now % windowMs) / windowMs;

        String currentKey  = "ratelimit:sw:" + clientId + ":" + endpoint + ":" + currentWindow;
        String previousKey = "ratelimit:sw:" + clientId + ":" + endpoint + ":" + previousWindow;

        Long result = redisTemplate.execute(
            script,
            List.of(currentKey, previousKey),
            String.valueOf(limit),
            String.valueOf(windowSeconds),
            String.format("%.6f", elapsedFraction)
        );

        if (result == null || result < 0) {
            
            long windowEndMs = (currentWindow + 1) * windowMs;
            long retryAfter = Math.max(1, (windowEndMs - now) / 1000);
            log.debug("SLIDING_WINDOW BLOCKED | retryAfter={}s", retryAfter);
            return AlgorithmResult.blocked(retryAfter);
        }

        log.debug("SLIDING_WINDOW ALLOWED | remaining={}", result);
        return AlgorithmResult.allowed(result);
    }
}