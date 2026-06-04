package com.ratelimiter.algorithm;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;


@Component("TOKEN_BUCKET")
public class TokenBucketAlgorithm implements RateLimitAlgorithm {

    private static final Logger log = LoggerFactory.getLogger(TokenBucketAlgorithm.class);

    
    private static final String LUA_SCRIPT =
        "local capacity = tonumber(ARGV[1]) " +
        "local refillRateMs = tonumber(ARGV[2]) " +
        "local now = tonumber(ARGV[3]) " +
        "local ttl = tonumber(ARGV[4]) " +
        "local info = redis.call('HMGET', KEYS[1], 't', 'r') " +
        "local tokens = tonumber(info[1]) " +
        "local lastRefill = tonumber(info[2]) " +
        "if not tokens then " +
        "  tokens = capacity - 1 " +
        "  redis.call('HMSET', KEYS[1], 't', tostring(tokens), 'r', tostring(now)) " +
        "  redis.call('EXPIRE', KEYS[1], ttl) " +
        "  return math.floor(tokens) " +
        "end " +
        "local elapsed = now - lastRefill " +
        "tokens = math.min(capacity, tokens + elapsed / refillRateMs) " +
        "if tokens < 1 then " +
        "  redis.call('HMSET', KEYS[1], 't', tostring(tokens), 'r', tostring(now)) " +
        "  redis.call('EXPIRE', KEYS[1], ttl) " +
        "  return -1 " +
        "end " +
        "tokens = tokens - 1 " +
        "redis.call('HMSET', KEYS[1], 't', tostring(tokens), 'r', tostring(now)) " +
        "redis.call('EXPIRE', KEYS[1], ttl) " +
        "return math.floor(tokens)";

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    private final DefaultRedisScript<Long> script;

    public TokenBucketAlgorithm() {
        script = new DefaultRedisScript<>();
        script.setScriptText(LUA_SCRIPT);
        script.setResultType(Long.class);
    }

    @Override
    public AlgorithmResult execute(String clientId, String endpoint, int limit, int windowSeconds) {
        String key = "ratelimit:tb:" + clientId + ":" + endpoint;

        
        double refillRateMs = (windowSeconds * 1000.0) / limit;

        
        int ttlSeconds = windowSeconds * 2;

        long now = System.currentTimeMillis();

        Long result = redisTemplate.execute(
            script,
            List.of(key),
            String.valueOf(limit),
            String.format("%.4f", refillRateMs),
            String.valueOf(now),
            String.valueOf(ttlSeconds)
        );

        if (result == null || result < 0) {
            
            long retryAfter = Math.max(1, Math.round(refillRateMs / 1000.0));
            log.debug("TOKEN_BUCKET BLOCKED | key={} | retryAfter={}s", key, retryAfter);
            return AlgorithmResult.blocked(retryAfter);
        }

        log.debug("TOKEN_BUCKET ALLOWED | key={} | remaining={}", key, result);
        return AlgorithmResult.allowed(result);
    }
}