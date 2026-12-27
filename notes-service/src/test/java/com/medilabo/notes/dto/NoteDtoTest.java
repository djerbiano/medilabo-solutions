package com.medilabo.notes.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class NoteDtoTest {

    // Les espaces au début et à la fin de la note sont retirés
    @Test
    void contentIsTrimmed() {
        NoteDto dto = new NoteDto(null, 1L, "  Poids stable ", null);

        assertEquals("Poids stable", dto.content());
    }

    // Contenu absent : pas d'erreur ici, c'est @NotBlank qui répondra « Le contenu de la note est obligatoire »
    @Test
    void missingContent() {
        NoteDto dto = new NoteDto(null, 1L, null, null);

        assertNull(dto.content());
    }
}
