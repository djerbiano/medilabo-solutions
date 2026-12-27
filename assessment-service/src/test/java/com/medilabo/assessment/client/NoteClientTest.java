package com.medilabo.assessment.client;

import com.medilabo.assessment.dto.NoteDto;
import com.medilabo.assessment.exception.PatientNotFoundException;
import com.medilabo.assessment.exception.ServiceUnavailableException;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class NoteClientTest {
    // Indique à Spring en quoi transformer le JSON reçu : une liste de NoteDto.
    // Pour un seul objet, on écrit PatientDto.class. Mais List<NoteDto>.class n'existe pas : quand le programme tourne,
    // Java oublie ce qu'il y a entre < > et sait seulement que c'est une List.
    // ParameterizedTypeReference garde le type complet pour Spring. NoteClient utilise le même type.
    private static final ParameterizedTypeReference<List<NoteDto>> NOTE_LIST = new ParameterizedTypeReference<>() {
    };

    // Faux RestClient : aucun appel réseau. RETURNS_DEEP_STUBS permet d'écrire get().uri()... dans when(...)
    private final RestClient restClient = mock(RestClient.class, RETURNS_DEEP_STUBS);
    private final NoteClient noteClient = new NoteClient(restClient);

    @Test
    void findByPatId_validPatient() {
        List<NoteDto> notes = List.of(new NoteDto("Poids stable"), new NoteDto("Vertige"));
        when(restClient.get().uri("/api/notes/patient/{patId}", 1L).retrieve().body(NOTE_LIST)).thenReturn(notes);

        assertEquals(notes, noteClient.findByPatId(1L));
    }

    // notes-service répond 404
    @Test
    void findByPatId_unknownPatient() {
        when(restClient.get().uri("/api/notes/patient/{patId}", 999L).retrieve().body(NOTE_LIST))
                .thenThrow(HttpClientErrorException.create(HttpStatus.NOT_FOUND, "", null, null, null));

        assertThrows(PatientNotFoundException.class, () -> noteClient.findByPatId(999L));
    }

    // notes-service est arrêté
    @Test
    void findByPatId_serviceUnavailable() {
        when(restClient.get().uri("/api/notes/patient/{patId}", 1L).retrieve().body(NOTE_LIST))
                .thenThrow(new ResourceAccessException("Connexion refusée"));

        assertThrows(ServiceUnavailableException.class, () -> noteClient.findByPatId(1L));
    }
}
