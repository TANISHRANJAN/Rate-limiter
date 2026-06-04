package com.ratelimiter.model.dto;

public class RuleRequest {

    private Long clientId;
    private String endpoint;
    private int requestLimit;
    private int windowSizeSeconds;
    private String algorithm;

    public RuleRequest() {}

    public RuleRequest(Long clientId, String endpoint, int requestLimit, int windowSizeSeconds, String algorithm) {
        this.clientId = clientId;
        this.endpoint = endpoint;
        this.requestLimit = requestLimit;
        this.windowSizeSeconds = windowSizeSeconds;
        this.algorithm = algorithm;
    }

    public Long getClientId() { return clientId; }
    public void setClientId(Long clientId) { this.clientId = clientId; }

    public String getEndpoint() { return endpoint; }
    public void setEndpoint(String endpoint) { this.endpoint = endpoint; }

    public int getRequestLimit() { return requestLimit; }
    public void setRequestLimit(int requestLimit) { this.requestLimit = requestLimit; }

    public int getWindowSizeSeconds() { return windowSizeSeconds; }
    public void setWindowSizeSeconds(int windowSizeSeconds) { this.windowSizeSeconds = windowSizeSeconds; }

    public String getAlgorithm() { return algorithm; }
    public void setAlgorithm(String algorithm) { this.algorithm = algorithm; }
}