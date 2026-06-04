package com.ratelimiter.model;

public class RateLimitResponse {

    private boolean allowed;
    private long remaining;
    private String message;
    private long retryAfterSeconds;
    private String instanceId; 

    public RateLimitResponse() {}

    public RateLimitResponse(boolean allowed, long remaining,
                              String message, long retryAfterSeconds) {
        this.allowed = allowed;
        this.remaining = remaining;
        this.message = message;
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public boolean isAllowed() { return allowed; }
    public void setAllowed(boolean allowed) { this.allowed = allowed; }

    public long getRemaining() { return remaining; }
    public void setRemaining(long remaining) { this.remaining = remaining; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public long getRetryAfterSeconds() { return retryAfterSeconds; }
    public void setRetryAfterSeconds(long retryAfterSeconds) {
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public String getInstanceId() { return instanceId; }
    public void setInstanceId(String instanceId) { this.instanceId = instanceId; }
}