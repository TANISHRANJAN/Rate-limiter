package com.ratelimiter.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.ratelimiter.model.entity.Client;

@Repository
public interface ClientRepository extends JpaRepository<Client, Long> {

    
    Optional<Client> findByApiKey(String apiKey);

    
    boolean existsByApiKey(String apiKey);
}