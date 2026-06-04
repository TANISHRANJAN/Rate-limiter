package com.ratelimiter.algorithm;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;


@Component("FIXED_WINDOW")
public class FixedWindowAlgorithm implements RateLimitAlgorithm {

    private static final Logger log = LoggerFactory.getLogger(FixedWindowAlgorithm.class);

    
    private static final String LUA_SCRIPT =
        "local limit = tonumber(ARGV[1]) " +
        "local windowSeconds = tonumber(ARGV[2]) " +
        "local count = redis.call('INCR', KEYS[1]) " +
        "if count == 1 then " +
        "  redis.call('EXPIRE', KEYS[1], windowSeconds) " +
        "end " +
        "if count > limit then " +
        "  return -1 " +
        "else " +
        "  return limit - count " +
        "end";

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    private final DefaultRedisScript<Long> script;

    public FixedWindowAlgorithm() {
        script = new DefaultRedisScript<>();
        script.setScriptText(LUA_SCRIPT);
        script.setResultType(Long.class);
    }

    @Override
    public AlgorithmResult execute(String clientId, String endpoint, int limit, int windowSeconds) {
        
        long windowNumber = System.currentTimeMillis() / (windowSeconds * 1000L);
        String key = "ratelimit:fw:" + clientId + ":" + endpoint + ":" + windowNumber;

        Long result = redisTemplate.execute(
            script,
            List.of(key),
            String.valueOf(limit),
            String.valueOf(windowSeconds)
        );

        if (result == null || result < 0) {
            
            long windowEndMs = (windowNumber + 1) * windowSeconds * 1000L;
            long retryAfter = Math.max(1, (windowEndMs - System.currentTimeMillis()) / 1000);
            log.debug("FIXED_WINDOW BLOCKED | key={} | retryAfter={}s", key, retryAfter);
            return AlgorithmResult.blocked(retryAfter);
        }

        log.debug("FIXED_WINDOW ALLOWED | key={} | remaining={}", key, result);
        return AlgorithmResult.allowed(result);
    }
}