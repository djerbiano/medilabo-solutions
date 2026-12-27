package com.medilabo.notes.dto;

import com.medilabo.notes.model.Note;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NoteMapperTest {
    private static final LocalDateTime OLD_DATE = LocalDateTime.of(2020, 1, 1, 10, 0);

    private final NoteMapper noteMapper = new NoteMapper();

    // De la base vers l'API
    @Test
    void toDto() {
        Note note = new Note(1L, "Poids stable", OLD_DATE);
        note.setId("abc");

        assertEquals(new NoteDto("abc", 1L, "Poids stable", OLD_DATE), noteMapper.toDto(note));
    }

    // De l'API vers la base : l'id et la date envoyés sont ignorés.
    // MongoDB crée l'id, et la date est celle de l'ajout.
    @Test
    void toEntity() {
        NoteDto dto = new NoteDto("abc", 1L, "Poids stable", OLD_DATE);

        Note note = noteMapper.toEntity(dto);

        assertNull(note.getId());
        assertEquals(1L, note.getPatId());
        assertEquals("Poids stable", note.getContent());
        assertTrue(note.getCreatedAt().isAfter(OLD_DATE));
    }
}
