package com.medilabo.notes.service;

import com.medilabo.notes.client.PatientClient;
import com.medilabo.notes.dto.NoteDto;
import com.medilabo.notes.dto.NoteMapper;
import com.medilabo.notes.exception.PatientNotFoundException;
import com.medilabo.notes.exception.PatientServiceUnavailableException;
import com.medilabo.notes.model.Note;
import com.medilabo.notes.repository.NoteRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NoteServiceTest {
    // Faux repository et faux client : aucun accès à MongoDB ni à patient-service.
    // Par défaut, le faux checkPatientExists ne fait rien : cela veut dire que le patient existe.
    private final NoteRepository noteRepository = mock(NoteRepository.class);
    private final PatientClient patientClient = mock(PatientClient.class);
    private final NoteService noteService = new NoteService(noteRepository, new NoteMapper(), patientClient);

    @Test
    void findByPatId_validPatient() {
        Note recent = new Note(1L, "Vertige", LocalDateTime.of(2026, 11, 2, 10, 0));
        Note old = new Note(1L, "Poids stable", LocalDateTime.of(2026, 11, 1, 10, 0));
        when(noteRepository.findByPatIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(recent, old));

        List<NoteDto> notes = noteService.findByPatId(1L);

        assertEquals(2, notes.size());
        assertEquals("Vertige", notes.get(0).content());
        assertEquals("Poids stable", notes.get(1).content());
    }

    // doThrow = « lance cette exception quand on appelle checkPatientExists(999) ».
    // On n'écrit pas when(...).thenThrow(...) comme d'habitude, car checkPatientExists ne rend rien (void) :
    // Java refuse une méthode void à l'intérieur de when(...).
    @Test
    void findByPatId_unknownPatient() {
        doThrow(new PatientNotFoundException(999L)).when(patientClient).checkPatientExists(999L);

        assertThrows(PatientNotFoundException.class, () -> noteService.findByPatId(999L));
    }

    @Test
    void create_validPatient() {
        // save rend la note qu'il a reçue
        when(noteRepository.save(any())).thenAnswer(call -> call.getArgument(0));

        NoteDto result = noteService.create(new NoteDto(null, 1L, "Poids stable", null));

        assertEquals(1L, result.patId());
        assertEquals("Poids stable", result.content());
        verify(noteRepository).save(any());
    }

    @Test
    void create_unknownPatient() {
        doThrow(new PatientNotFoundException(999L)).when(patientClient).checkPatientExists(999L);
        NoteDto dto = new NoteDto(null, 999L, "Poids stable", null);

        assertThrows(PatientNotFoundException.class, () -> noteService.create(dto));
        verify(noteRepository, never()).save(any());
    }

    // On ne peut pas vérifier que le patient existe : la note n'est pas enregistrée
    @Test
    void create_patientServiceUnavailable() {
        doThrow(new PatientServiceUnavailableException(null)).when(patientClient).checkPatientExists(1L);
        NoteDto dto = new NoteDto(null, 1L, "Poids stable", null);

        assertThrows(PatientServiceUnavailableException.class, () -> noteService.create(dto));
        verify(noteRepository, never()).save(any());
    }
}
