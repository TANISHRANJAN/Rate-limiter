package com.ratelimiter.algorithm;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;


@Component
public class AlgorithmFactory {

    @Autowired
    private FixedWindowAlgorithm fixedWindowAlgorithm;

    @Autowired
    private SlidingWindowAlgorithm slidingWindowAlgorithm;

    @Autowired
    private TokenBucketAlgorithm tokenBucketAlgorithm;

    public RateLimitAlgorithm getAlgorithm(String algorithmName) {

        if (algorithmName == null) {
            return fixedWindowAlgorithm;
        }

        return switch (algorithmName.toUpperCase()) {
            case "SLIDING_WINDOW" -> slidingWindowAlgorithm;
            case "TOKEN_BUCKET"   -> tokenBucketAlgorithm;
            default               -> fixedWindowAlgorithm;  
        };
    }
}