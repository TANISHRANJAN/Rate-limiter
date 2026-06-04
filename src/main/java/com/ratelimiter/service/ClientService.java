package com.ratelimiter.service;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.ratelimiter.exception.ClientNotFoundException;
import com.ratelimiter.model.dto.ClientRequest;
import com.ratelimiter.model.dto.ClientResponse;
import com.ratelimiter.model.entity.Client;
import com.ratelimiter.repository.ClientRepository;

@Service
public class ClientService {

    @Autowired
    private ClientRepository clientRepository;

    
    public ClientResponse registerClient(ClientRequest request) {

        if (request.getName() == null || request.getName().isBlank()) {
            throw new IllegalArgumentException("Client name cannot be empty");
        }

        Client client = new Client();
        client.setName(request.getName().trim());
        client.setApiKey(UUID.randomUUID().toString());

        Client saved = clientRepository.save(client);
        return toResponse(saved);
    }

    
    public ClientResponse getClientById(Long id) {
        Client client = clientRepository.findById(id)
            .orElseThrow(() -> new ClientNotFoundException("Client not found with id: " + id));
        return toResponse(client);
    }

    
    public List<ClientResponse> getAllClients() {
        return clientRepository.findAll()
            .stream()
            .map(this::toResponse)
            .collect(Collectors.toList());
    }

    
    public void deactivateClient(Long id) {
        Client client = clientRepository.findById(id)
            .orElseThrow(() -> new ClientNotFoundException("Client not found with id: " + id));
        client.setActive(false);
        clientRepository.save(client);
    }

    
    private ClientResponse toResponse(Client client) {
        return new ClientResponse(
            client.getId(),
            client.getName(),
            client.getApiKey(),
            client.isActive(),
            client.getCreatedAt()
        );
    }
}