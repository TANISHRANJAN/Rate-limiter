package com.ratelimiter.model.dto;

import java.time.LocalDateTime;

public class ClientResponse {

    private Long id;
    private String name;
    private String apiKey;
    private boolean active;
    private LocalDateTime createdAt;

    public ClientResponse() {}

    public ClientResponse(Long id, String name, String apiKey, boolean active, LocalDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.apiKey = apiKey;
        this.active = active;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}