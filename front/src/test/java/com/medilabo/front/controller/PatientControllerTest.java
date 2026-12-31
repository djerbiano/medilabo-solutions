package com.medilabo.front.controller;

import com.medilabo.front.client.AssessmentClient;
import com.medilabo.front.client.NoteClient;
import com.medilabo.front.client.PatientClient;
import com.medilabo.front.dto.PatientDto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Démarre seulement la partie web (contrôleur, GlobalExceptionHandler et pages HTML), sans vrai serveur
@WebMvcTest(PatientController.class)
class PatientControllerTest {
    private static final PatientDto PATIENT =
            new PatientDto(1L, "Test", "TestNone", LocalDate.of(1966, 12, 31), 'F', null, null);

    // Le patient saisi dans le formulaire : il n'a pas encore d'id
    private static final PatientDto NEW_PATIENT =
            new PatientDto(null, "Test", "TestNone", LocalDate.of(1966, 12, 31), 'F', null, null);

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
}
