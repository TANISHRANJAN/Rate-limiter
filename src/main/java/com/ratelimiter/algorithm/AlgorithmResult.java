package com.ratelimiter.algorithm;

public class AlgorithmResult {

    private final boolean allowed;
    private final long remaining;
    private final long retryAfterSeconds;

    private AlgorithmResult(boolean allowed, long remaining, long retryAfterSeconds) {
        this.allowed = allowed;
        this.remaining = remaining;
        this.retryAfterSeconds = retryAfterSeconds;
    }

    
    public static AlgorithmResult allowed(long remaining) {
        return new AlgorithmResult(true, remaining, 0);
    }

    
    public static AlgorithmResult blocked(long retryAfterSeconds) {
        return new AlgorithmResult(false, 0, retryAfterSeconds);
    }

    public boolean isAllowed() { return allowed; }
    public long getRemaining() { return remaining; }
    public long getRetryAfterSeconds() { return retryAfterSeconds; }
}