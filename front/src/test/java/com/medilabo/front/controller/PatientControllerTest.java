package com.medilabo.front.controller;

import com.medilabo.front.client.AssessmentClient;
import com.medilabo.front.client.NoteClient;
import com.medilabo.front.client.PatientClient;
import com.medilabo.front.dto.AssessmentDto;
import com.medilabo.front.dto.NoteDto;
import com.medilabo.front.dto.PatientDto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Démarre seulement la partie web (contrôleur, GlobalExceptionHandler et pages HTML), sans vrai serveur
// addFilters = false : sans la connexion, qui est testée à part dans SecurityTest
@WebMvcTest(PatientController.class)
@AutoConfigureMockMvc(addFilters = false)
class PatientControllerTest {
    private static final PatientDto PATIENT =
            new PatientDto(1L, "Test", "TestNone", LocalDate.of(1966, 12, 31), 'F', null, null);

    // Le patient saisi dans le formulaire : il n'a pas encore d'id
    private static final PatientDto NEW_PATIENT =
            new PatientDto(null, "Test", "TestNone", LocalDate.of(1966, 12, 31), 'F', null, null);

    private static final NoteDto NOTE =
            new NoteDto("abc", 1L, "Poids stable", LocalDateTime.of(2026, 11, 1, 21, 0));
    // La note saisie dans le formulaire : elle n'a pas encore d'id ni de date
    private static final NoteDto NEW_NOTE = new NoteDto(null, 1L, "Poids stable", null);
    private static final AssessmentDto ASSESSMENT = new AssessmentDto(1L, "None");

    // Envoie de fausses requêtes HTTP au contrôleur
    @Autowired
    private MockMvc mockMvc;

    // Faux clients, donnés au contrôleur par Spring : aucun appel au gateway
    @MockitoBean
    private PatientClient patientClient;
    @MockitoBean
    private NoteClient noteClient;
    @MockitoBean
    private AssessmentClient assessmentClient;

    // redirectedUrl = l'adresse vers laquelle le navigateur est renvoyé
    @Test
    void home() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(redirectedUrl("/patients"));
    }

    // view = la page HTML choisie par le contrôleur
    // model = ce que le contrôleur envoie à cette page pour l'afficher (ici, la liste des patients)
    @Test
    void list() throws Exception {
        when(patientClient.findAll()).thenReturn(List.of(PATIENT));

        mockMvc.perform(get("/patients"))
                .andExpect(status().isOk())
                .andExpect(view().name("patients/list"))
                .andExpect(model().attribute("patients", List.of(PATIENT)));
    }

    // ResourceAccessException = le gateway ne répond pas
    @Test
    void list_serviceUnavailable() throws Exception {
        when(patientClient.findAll()).thenThrow(new ResourceAccessException("Connexion refusée"));

        mockMvc.perform(get("/patients"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(view().name("error/service-unavailable"));
    }

    @Test
    void showCreateForm() throws Exception {
        mockMvc.perform(get("/patients/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("patients/form"));
    }

    // param = un champ rempli dans le formulaire
    @Test
    void create_validPatient() throws Exception {
        mockMvc.perform(post("/patients")
                        .param("firstName", "Test")
                        .param("lastName", "TestNone")
                        .param("birthDate", "1966-12-31")
                        .param("gender", "F"))
                .andExpect(redirectedUrl("/patients"));

        verify(patientClient).create(NEW_PATIENT);
    }

    // Formulaire vide : attributeHasFieldErrors vérifie que ces champs sont en erreur. Rien n'est envoyé au gateway
    @Test
    void create_invalidData() throws Exception {
        mockMvc.perform(post("/patients"))
                .andExpect(view().name("patients/form"))
                .andExpect(model().attributeHasFieldErrors("patient", "firstName", "lastName", "birthDate", "gender"));

        verify(patientClient, never()).create(any());
    }

    // Conflict = le code 409 : ce patient existe déjà. Le formulaire est réaffiché avec une erreur
    @Test
    void create_duplicatePatient() throws Exception {
        when(patientClient.create(NEW_PATIENT)).thenThrow(HttpClientErrorException.Conflict.class);

        mockMvc.perform(post("/patients")
                        .param("firstName", "Test")
                        .param("lastName", "TestNone")
                        .param("birthDate", "1966-12-31")
                        .param("gender", "F"))
                .andExpect(view().name("patients/form"))
                .andExpect(model().attributeHasErrors("patient"));
    }

    // La fiche affiche le patient, ses notes et son niveau de risque
    @Test
    void showDetails() throws Exception {
        when(patientClient.findById(1L)).thenReturn(PATIENT);
        when(noteClient.findByPatId(1L)).thenReturn(List.of(NOTE));
        when(assessmentClient.findByPatId(1L)).thenReturn(ASSESSMENT);

        mockMvc.perform(get("/patients/1"))
                .andExpect(status().isOk())
                .andExpect(view().name("patients/details"))
                .andExpect(model().attribute("patient", PATIENT))
                .andExpect(model().attribute("notes", List.of(NOTE)))
                .andExpect(model().attribute("assessment", ASSESSMENT));
    }

    // NotFound = le code 404 : ce patient n'existe pas
    @Test
    void showDetails_unknownPatient() throws Exception {
        when(patientClient.findById(999L)).thenThrow(HttpClientErrorException.NotFound.class);

        mockMvc.perform(get("/patients/999"))
                .andExpect(status().isNotFound());
    }

    // abc n'est pas un nombre : même page que pour un patient qui n'existe pas
    @Test
    void showDetails_invalidId() throws Exception {
        mockMvc.perform(get("/patients/abc"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));
    }

    // Sans les notes, la fiche s'affiche quand même, et le risque n'est pas demandé car il se calcule avec les notes
    @Test
    void showDetails_notesUnavailable() throws Exception {
        when(patientClient.findById(1L)).thenReturn(PATIENT);
        when(noteClient.findByPatId(1L)).thenThrow(new ResourceAccessException("Connexion refusée"));

        mockMvc.perform(get("/patients/1"))
                .andExpect(status().isOk())
                .andExpect(view().name("patients/details"))
                .andExpect(model().attribute("notesUnavailable", true))
                .andExpect(model().attribute("riskUnavailable", true));

        verify(assessmentClient, never()).findByPatId(1L);
    }

    // Sans le risque, la fiche s'affiche quand même, avec les notes
    @Test
    void showDetails_riskUnavailable() throws Exception {
        when(patientClient.findById(1L)).thenReturn(PATIENT);
        when(noteClient.findByPatId(1L)).thenReturn(List.of(NOTE));
        when(assessmentClient.findByPatId(1L)).thenThrow(new ResourceAccessException("Connexion refusée"));

        mockMvc.perform(get("/patients/1"))
                .andExpect(status().isOk())
                .andExpect(view().name("patients/details"))
                .andExpect(model().attribute("notes", List.of(NOTE)))
                .andExpect(model().attribute("riskUnavailable", true));
    }

    // Le patient vient de l'adresse (/patients/1/notes), le contenu vient du formulaire
    @Test
    void addNote_validNote() throws Exception {
        mockMvc.perform(post("/patients/1/notes").param("content", "Poids stable"))
                .andExpect(redirectedUrl("/patients/1"));

        verify(noteClient).create(NEW_NOTE);
    }

    // Note vide : la fiche est réaffichée avec une erreur sur le contenu. Rien n'est envoyé au gateway
    @Test
    void addNote_invalidData() throws Exception {
        when(patientClient.findById(1L)).thenReturn(PATIENT);
        when(assessmentClient.findByPatId(1L)).thenReturn(ASSESSMENT);

        mockMvc.perform(post("/patients/1/notes").param("content", ""))
                .andExpect(view().name("patients/details"))
                .andExpect(model().attributeHasFieldErrors("newNote", "content"));

        verify(noteClient, never()).create(any());
    }

    @Test
    void addNote_unknownPatient() throws Exception {
        when(noteClient.create(any())).thenThrow(HttpClientErrorException.NotFound.class);

        mockMvc.perform(post("/patients/999/notes").param("content", "Poids stable"))
                .andExpect(status().isNotFound());
    }

    // La note n'est pas enregistrée : la fiche est réaffichée avec une erreur
    @Test
    void addNote_notesUnavailable() throws Exception {
        when(patientClient.findById(1L)).thenReturn(PATIENT);
        when(noteClient.create(NEW_NOTE)).thenThrow(new ResourceAccessException("Connexion refusée"));
        when(noteClient.findByPatId(1L)).thenThrow(new ResourceAccessException("Connexion refusée"));

        mockMvc.perform(post("/patients/1/notes").param("content", "Poids stable"))
                .andExpect(view().name("patients/details"))
                .andExpect(model().attributeHasErrors("newNote"));
    }

    // Le formulaire de modification est déjà rempli avec le patient
    @Test
    void showEditForm() throws Exception {
        when(patientClient.findById(1L)).thenReturn(PATIENT);

        mockMvc.perform(get("/patients/1/edit"))
                .andExpect(status().isOk())
                .andExpect(view().name("patients/form"))
                .andExpect(model().attribute("patient", PATIENT));
    }

    @Test
    void showEditForm_unknownPatient() throws Exception {
        when(patientClient.findById(999L)).thenThrow(HttpClientErrorException.NotFound.class);

        mockMvc.perform(get("/patients/999/edit"))
                .andExpect(status().isNotFound());
    }

    // PATIENT a l'id 1 : Spring le prend dans l'adresse (/patients/1)
    @Test
    void update_validPatient() throws Exception {
        mockMvc.perform(post("/patients/1")
                        .param("firstName", "Test")
                        .param("lastName", "TestNone")
                        .param("birthDate", "1966-12-31")
                        .param("gender", "F"))
                .andExpect(redirectedUrl("/patients"));

        verify(patientClient).update(1L, PATIENT);
    }

    @Test
    void update_invalidData() throws Exception {
        mockMvc.perform(post("/patients/1"))
                .andExpect(view().name("patients/form"))
                .andExpect(model().attributeHasFieldErrors("patient", "firstName", "lastName", "birthDate", "gender"));

        verify(patientClient, never()).update(any(), any());
    }

    @Test
    void update_duplicatePatient() throws Exception {
        when(patientClient.update(1L, PATIENT)).thenThrow(HttpClientErrorException.Conflict.class);

        mockMvc.perform(post("/patients/1")
                        .param("firstName", "Test")
                        .param("lastName", "TestNone")
                        .param("birthDate", "1966-12-31")
                        .param("gender", "F"))
                .andExpect(view().name("patients/form"))
                .andExpect(model().attributeHasErrors("patient"));
    }

    @Test
    void update_unknownPatient() throws Exception {
        when(patientClient.update(any(), any())).thenThrow(HttpClientErrorException.NotFound.class);

        mockMvc.perform(post("/patients/999")
                        .param("firstName", "Test")
                        .param("lastName", "TestNone")
                        .param("birthDate", "1966-12-31")
                        .param("gender", "F"))
                .andExpect(status().isNotFound());
    }
}
