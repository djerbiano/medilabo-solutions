package com.medilabo.gateway.exception;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ServiceUnavailableHandlerTest {
    private final ServiceUnavailableHandler handler = new ServiceUnavailableHandler();

    // Service arrêté : l'erreur de connexion devient une erreur 503.
    // null = la requête, handle ne s'en sert pas. block() attend le résultat du Mono et lance l'erreur.
    @Test
    void handle_connectionError() {
        Mono<Void> result = handler.handle(null, new IOException("Connexion refusée"));

        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> result.block());
        assertEquals(503, error.getStatusCode().value());
    }

    // Autre erreur : elle n'est pas transformée en 503
    @Test
    void handle_otherError() {
        Mono<Void> result = handler.handle(null, new IllegalArgumentException("Autre erreur"));

        assertThrows(IllegalArgumentException.class, () -> result.block());
    }
}
