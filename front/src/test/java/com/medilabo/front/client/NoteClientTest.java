package com.medilabo.front.client;

import com.medilabo.front.dto.NoteDto;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class NoteClientTest {
    // Indique à Spring en quoi transformer le JSON reçu : une liste de NoteDto (List<NoteDto>.class n'existe pas)
    private static final ParameterizedTypeReference<List<NoteDto>> NOTE_LIST = new ParameterizedTypeReference<>() {
    };
    private static final NoteDto NOTE = new NoteDto(null, 1L, "Poids stable", null);

    // Faux RestClient : aucun appel réseau. RETURNS_DEEP_STUBS permet d'écrire get().uri()... dans when(...)
    private final RestClient restClient = mock(RestClient.class, RETURNS_DEEP_STUBS);
    private final NoteClient noteClient = new NoteClient(restClient);

    @Test
    void findByPatId() {
        List<NoteDto> notes = List.of(NOTE);
        when(restClient.get().uri("/api/notes/patient/{patId}", 1L).retrieve().body(NOTE_LIST)).thenReturn(notes);

        assertEquals(notes, noteClient.findByPatId(1L));
    }

    // Le premier body = ce qu'on envoie, le deuxième = ce qu'on reçoit
    @Test
    void create() {
        when(restClient.post().uri("/api/notes").body(NOTE).retrieve().body(NoteDto.class)).thenReturn(NOTE);

        assertEquals(NOTE, noteClient.create(NOTE));
    }
}
