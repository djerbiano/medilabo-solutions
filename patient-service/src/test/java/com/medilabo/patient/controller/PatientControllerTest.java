package com.medilabo.patient.controller;

import com.medilabo.patient.dto.PatientDto;
import com.medilabo.patient.exception.GenderNotFoundException;
import com.medilabo.patient.exception.PatientAlreadyExistsException;
import com.medilabo.patient.exception.PatientNotFoundException;
import com.medilabo.patient.service.PatientService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Démarre seulement la partie web (contrôleur et GlobalExceptionHandler), sans vrai serveur ni base
@WebMvcTest(PatientController.class)
class PatientControllerTest {
    private static final LocalDate BIRTH_DATE = LocalDate.of(1966, 12, 31);

    // Le JSON envoyé, et le même contenu en objet Java
    private static final String VALID_JSON = """
            {"firstName": "Test", "lastName": "TestNone", "birthDate": "1966-12-31", "gender": "F"}
            """;
    private static final PatientDto DTO = new PatientDto(null, "Test", "TestNone", BIRTH_DATE, 'F', null, null);

    // Prénom vide et date de naissance dans le futur
    private static final String INVALID_JSON = """
            {"firstName": "", "lastName": "TestNone", "birthDate": "2999-01-01", "gender": "F"}
            """;

    // Le patient rendu par le service : comme DTO, avec un id
    private static final PatientDto SAVED = new PatientDto(1L, "Test", "TestNone", BIRTH_DATE, 'F', null, null);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PatientService patientService;

    @Test
    void findAll() throws Exception {
        when(patientService.findAll()).thenReturn(List.of(SAVED));

        mockMvc.perform(get("/api/patients"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].birthDate").value("1966-12-31"));
    }

    @Test
    void findById_validPatient() throws Exception {
        when(patientService.findById(1L)).thenReturn(SAVED);

        mockMvc.perform(get("/api/patients/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Test"));
    }

    @Test
    void findById_unknownPatient() throws Exception {
        when(patientService.findById(999L)).thenThrow(new PatientNotFoundException(999L));

        mockMvc.perform(get("/api/patients/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Patient introuvable : 999"));
    }

    @Test
    void findById_invalidId() throws Exception {
        mockMvc.perform(get("/api/patients/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Valeur invalide pour le paramètre id : abc"));
    }

    @Test
    void create_validPatient() throws Exception {
        when(patientService.create(DTO)).thenReturn(SAVED);

        mockMvc.perform(post("/api/patients").contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void create_invalidData() throws Exception {
        mockMvc.perform(post("/api/patients").contentType(MediaType.APPLICATION_JSON).content(INVALID_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.firstName").value("Le prénom est obligatoire"))
                .andExpect(jsonPath("$.errors.birthDate")
                        .value("La date de naissance ne peut pas être dans le futur"));

        verify(patientService, never()).create(any());
    }

    @Test
    void create_unknownGender() throws Exception {
        when(patientService.create(DTO)).thenThrow(new GenderNotFoundException('X'));

        mockMvc.perform(post("/api/patients").contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Genre inconnu : X"));
    }

    @Test
    void create_existingPatient() throws Exception {
        when(patientService.create(DTO)).thenThrow(new PatientAlreadyExistsException("Test", "TestNone", BIRTH_DATE));

        mockMvc.perform(post("/api/patients").contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Un patient existe déjà : Test TestNone né(e) le 1966-12-31"));
    }

    // Deux ajouts du même patient en même temps : le service n'a rien vu, c'est la base qui refuse
    @Test
    void create_refusedByDatabase() throws Exception {
        when(patientService.create(DTO)).thenThrow(new DataIntegrityViolationException("Duplicate entry"));

        mockMvc.perform(post("/api/patients").contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail")
                        .value("Enregistrement refusé par la base : un patient identique existe déjà"));
    }

    @Test
    void create_unreadableJson() throws Exception {
        mockMvc.perform(post("/api/patients").contentType(MediaType.APPLICATION_JSON).content("{abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Corps de la requête illisible : JSON mal formé ou valeur au "
                        + "mauvais format (date attendue au format AAAA-MM-JJ, genre sur une seule lettre)"));
    }

    @Test
    void create_notJson() throws Exception {
        mockMvc.perform(post("/api/patients").contentType(MediaType.TEXT_PLAIN).content("bonjour"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.detail").value("Format non accepté : le corps de la requête doit être en JSON"));
    }

    @Test
    void update_validPatient() throws Exception {
        when(patientService.update(1L, DTO)).thenReturn(SAVED);

        mockMvc.perform(put("/api/patients/1").contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void update_invalidData() throws Exception {
        mockMvc.perform(put("/api/patients/1").contentType(MediaType.APPLICATION_JSON).content(INVALID_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Données invalides"));

        verify(patientService, never()).update(any(), any());
    }

    @Test
    void unknownUrl() throws Exception {
        mockMvc.perform(get("/api/inconnu"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Aucune ressource ne correspond à cette URL"));
    }

    @Test
    void methodNotAllowed() throws Exception {
        mockMvc.perform(delete("/api/patients/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.detail").value("La méthode DELETE n'est pas autorisée sur cette URL"));
    }
}
