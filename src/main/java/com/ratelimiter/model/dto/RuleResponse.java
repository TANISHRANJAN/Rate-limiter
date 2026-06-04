package com.ratelimiter.model.dto;

import java.time.LocalDateTime;

public class RuleResponse {

    private Long id;
    private Long clientId;
    private String clientName;
    private String endpoint;
    private int requestLimit;
    private int windowSizeSeconds;
    private String algorithm;
    private boolean active;
    private LocalDateTime createdAt;

    public RuleResponse() {}

    public RuleResponse(Long id, Long clientId, String clientName, String endpoint,
                        int requestLimit, int windowSizeSeconds, String algorithm,
                        boolean active, LocalDateTime createdAt) {
        this.id = id;
        this.clientId = clientId;
        this.clientName = clientName;
        this.endpoint = endpoint;
        this.requestLimit = requestLimit;
        this.windowSizeSeconds = windowSizeSeconds;
        this.algorithm = algorithm;
        this.active = active;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getClientId() { return clientId; }
    public void setClientId(Long clientId) { this.clientId = clientId; }

    public String getClientName() { return clientName; }
    public void setClientName(String clientName) { this.clientName = clientName; }

    public String getEndpoint() { return endpoint; }
    public void setEndpoint(String endpoint) { this.endpoint = endpoint; }

    public int getRequestLimit() { return requestLimit; }
    public void setRequestLimit(int requestLimit) { this.requestLimit = requestLimit; }

    public int getWindowSizeSeconds() { return windowSizeSeconds; }
    public void setWindowSizeSeconds(int windowSizeSeconds) { this.windowSizeSeconds = windowSizeSeconds; }

    public String getAlgorithm() { return algorithm; }
    public void setAlgorithm(String algorithm) { this.algorithm = algorithm; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}