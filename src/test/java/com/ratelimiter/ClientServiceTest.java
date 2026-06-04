package com.ratelimiter;

import com.ratelimiter.exception.ClientNotFoundException;
import com.ratelimiter.model.dto.ClientRequest;
import com.ratelimiter.model.dto.ClientResponse;
import com.ratelimiter.model.entity.Client;
import com.ratelimiter.repository.ClientRepository;
import com.ratelimiter.service.ClientService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClientServiceTest {

    @Mock
    private ClientRepository clientRepository;

    @InjectMocks
    private ClientService clientService;

    // ─────────────────────────────────────────────
    @Test
    void shouldRegisterClientWithGeneratedApiKey() {
        // Given
        Client saved = new Client();
        saved.setId(1L);
        saved.setName("Test App");
        saved.setApiKey("generated-uuid");
        saved.setActive(true);
        saved.setCreatedAt(LocalDateTime.now());

        when(clientRepository.save(any(Client.class))).thenReturn(saved);

        // When
        ClientResponse response = clientService.registerClient(new ClientRequest("Test App"));

        // Then
        assertEquals("Test App", response.getName());
        assertNotNull(response.getApiKey());
        assertTrue(response.isActive());
    }

    // ─────────────────────────────────────────────
    @Test
    void shouldGenerateDifferentApiKeyForEachClient() {
        // Capture what gets saved to the DB
        ArgumentCaptor<Client> captor = ArgumentCaptor.forClass(Client.class);

        Client c1 = new Client(1L, "App1", "key1", LocalDateTime.now(), true, null);
        Client c2 = new Client(2L, "App2", "key2", LocalDateTime.now(), true, null);
        when(clientRepository.save(any(Client.class)))
            .thenReturn(c1)
            .thenReturn(c2);

        clientService.registerClient(new ClientRequest("App1"));
        clientService.registerClient(new ClientRequest("App2"));

        verify(clientRepository, times(2)).save(captor.capture());

        List<Client> saved = captor.getAllValues();
        // The two generated API keys should be different
        assertNotEquals(saved.get(0).getApiKey(), saved.get(1).getApiKey());
    }

    // ─────────────────────────────────────────────
    @Test
    void shouldThrowWhenClientNotFoundById() {
        when(clientRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ClientNotFoundException.class, () ->
            clientService.getClientById(99L)
        );
    }

    // ─────────────────────────────────────────────
    @Test
    void shouldThrowWhenNameIsBlank() {
        assertThrows(IllegalArgumentException.class, () ->
            clientService.registerClient(new ClientRequest(""))
        );
    }

    // ─────────────────────────────────────────────
    @Test
    void shouldDeactivateClientNotDelete() {
        Client client = new Client(1L, "App", "key", LocalDateTime.now(), true, null);
        when(clientRepository.findById(1L)).thenReturn(Optional.of(client));
        when(clientRepository.save(any())).thenReturn(client);

        clientService.deactivateClient(1L);

        // Verify save was called (soft delete), NOT deleteById (hard delete)
        verify(clientRepository, times(1)).save(any(Client.class));
        verify(clientRepository, never()).deleteById(anyLong());
        assertFalse(client.isActive());
    }
}