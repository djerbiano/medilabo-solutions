package com.medilabo.notes.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NoteDtoTest {

    // La note est gardée comme le médecin l'a tapée : espaces et retour à la ligne (\n) compris
    @Test
    void contentIsNotChanged() {
        NoteDto dto = new NoteDto(null, 1L, "    Tension\n12/8 ", null);

        assertEquals("    Tension\n12/8 ", dto.content());
    }
}
