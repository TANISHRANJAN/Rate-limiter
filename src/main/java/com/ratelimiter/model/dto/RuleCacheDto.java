package com.ratelimiter.model.dto;

public class RuleCacheDto {

    private int requestLimit;
    private int windowSizeSeconds;
    private String algorithm;

    public RuleCacheDto() {}

    public RuleCacheDto(int requestLimit, int windowSizeSeconds, String algorithm) {
        this.requestLimit = requestLimit;
        this.windowSizeSeconds = windowSizeSeconds;
        this.algorithm = algorithm;
    }

    public int getRequestLimit() { return requestLimit; }
    public void setRequestLimit(int requestLimit) { this.requestLimit = requestLimit; }

    public int getWindowSizeSeconds() { return windowSizeSeconds; }
    public void setWindowSizeSeconds(int windowSizeSeconds) { this.windowSizeSeconds = windowSizeSeconds; }

    public String getAlgorithm() { return algorithm; }
    public void setAlgorithm(String algorithm) { this.algorithm = algorithm; }
}