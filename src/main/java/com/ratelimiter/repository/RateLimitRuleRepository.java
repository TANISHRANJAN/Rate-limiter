package com.ratelimiter.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.ratelimiter.model.entity.RateLimitRule;


@Repository
public interface RateLimitRuleRepository extends JpaRepository<RateLimitRule, Long> {

    Optional<RateLimitRule> findByClient_ApiKeyAndEndpointAndActiveTrue(String apiKey, String endpoint);

    List<RateLimitRule> findByClient_Id(Long clientId);
}