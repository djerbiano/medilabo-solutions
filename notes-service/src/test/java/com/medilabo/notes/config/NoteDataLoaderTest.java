package com.medilabo.notes.config;

import com.medilabo.notes.model.Note;
import com.medilabo.notes.repository.NoteRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NoteDataLoaderTest {
    // Faux repository : aucun accès à MongoDB
    private final NoteRepository noteRepository = mock(NoteRepository.class);
    private final NoteDataLoader noteDataLoader = new NoteDataLoader(noteRepository);

    // Premier démarrage : la collection est vide, les 9 notes du sujet sont enregistrées.
    // argThat = « vérifie que le paramètre reçu respecte cette condition » : ici, une liste de 9 notes.
    @Test
    void run_emptyCollection() {
        when(noteRepository.count()).thenReturn(0L);

        noteDataLoader.run();

        verify(noteRepository).saveAll(argThat((List<Note> notes) -> notes.size() == 9));
    }

    // Redémarrage : il y a déjà des notes, on n'ajoute rien (sinon elles seraient en double)
    @Test
    void run_notesAlreadyLoaded() {
        when(noteRepository.count()).thenReturn(9L);

        noteDataLoader.run();

        verify(noteRepository, never()).saveAll(any());
    }
}
