package com.ratelimiter.algorithm;

public interface RateLimitAlgorithm {

    
    AlgorithmResult execute(String clientId, String endpoint, int limit, int windowSeconds);
}