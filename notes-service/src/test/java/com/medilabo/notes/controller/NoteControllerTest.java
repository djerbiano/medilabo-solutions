package com.medilabo.notes.controller;

import com.medilabo.notes.dto.NoteDto;
import com.medilabo.notes.exception.PatientNotFoundException;
import com.medilabo.notes.exception.PatientServiceUnavailableException;
import com.medilabo.notes.service.NoteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Démarre seulement la partie web (contrôleur et GlobalExceptionHandler), sans vrai serveur ni base
@WebMvcTest(NoteController.class)
class NoteControllerTest {
    // Le JSON envoyé, et le même contenu en objet Java
    private static final String VALID_JSON = """
            {"patId": 1, "content": "Poids stable"}
            """;
    private static final NoteDto DTO = new NoteDto(null, 1L, "Poids stable", null);

    // La note rendue par le service : comme DTO, avec un id et une date
    private static final NoteDto SAVED = new NoteDto("abc", 1L, "Poids stable", LocalDateTime.of(2026, 11, 1, 21, 0));

    // Envoie de fausses requêtes HTTP au contrôleur
    @Autowired
    private MockMvc mockMvc;

    // Faux service, donné au contrôleur par Spring
    @MockitoBean
    private NoteService noteService;

    // jsonPath lit une valeur du JSON : $ = le début du JSON, [0] = le premier de la liste
    @Test
    void findByPatId_validPatient() throws Exception {
        when(noteService.findByPatId(1L)).thenReturn(List.of(SAVED));

        mockMvc.perform(get("/api/notes/patient/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].content").value("Poids stable"))
                .andExpect(jsonPath("$[0].createdAt").value("2026-11-01T21:00:00"));
    }

    @Test
    void findByPatId_unknownPatient() throws Exception {
        when(noteService.findByPatId(999L)).thenThrow(new PatientNotFoundException(999L));

        mockMvc.perform(get("/api/notes/patient/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Patient introuvable : 999"));
    }

    @Test
    void findByPatId_invalidId() throws Exception {
        mockMvc.perform(get("/api/notes/patient/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Valeur invalide pour le paramètre patId : abc"));
    }

    // La cause (« Connexion refusée ») est écrite dans les logs, elle ne doit pas être dans la réponse
    @Test
    void findByPatId_patientServiceUnavailable() throws Exception {
        when(noteService.findByPatId(1L))
                .thenThrow(new PatientServiceUnavailableException(new RuntimeException("Connexion refusée")));

        mockMvc.perform(get("/api/notes/patient/1"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").value("Service patient indisponible, réessayez plus tard"));
    }

    // contentType = « j'envoie du JSON », content = le texte envoyé
    @Test
    void create_validNote() throws Exception {
        when(noteService.create(DTO)).thenReturn(SAVED);

        mockMvc.perform(post("/api/notes").contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("abc"));
    }

    // JSON vide : il manque le patient et le contenu. Le service n'est jamais appelé
    @Test
    void create_invalidData() throws Exception {
        mockMvc.perform(post("/api/notes").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.patId").value("L'identifiant du patient est obligatoire"))
                .andExpect(jsonPath("$.errors.content").value("Le contenu de la note est obligatoire"));

        verify(noteService, never()).create(any());
    }

    // Une note faite seulement d'espaces est refusée par @NotBlank
    @Test
    void create_blankContent() throws Exception {
        mockMvc.perform(post("/api/notes").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patId\": 1, \"content\": \"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.content").value("Le contenu de la note est obligatoire"));

        verify(noteService, never()).create(any());
    }

    @Test
    void create_unreadableJson() throws Exception {
        mockMvc.perform(post("/api/notes").contentType(MediaType.APPLICATION_JSON).content("{abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Corps de la requête illisible : JSON mal formé ou valeur au "
                        + "mauvais format (patId doit être un nombre)"));
    }

    @Test
    void create_notJson() throws Exception {
        mockMvc.perform(post("/api/notes").contentType(MediaType.TEXT_PLAIN).content("bonjour"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.detail").value("Format non accepté : le corps de la requête doit être en JSON"));
    }

    @Test
    void unknownUrl() throws Exception {
        mockMvc.perform(get("/api/inconnu"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Aucune ressource ne correspond à cette URL"));
    }

    @Test
    void methodNotAllowed() throws Exception {
        mockMvc.perform(delete("/api/notes"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.detail").value("La méthode DELETE n'est pas autorisée sur cette URL"));
    }
}
