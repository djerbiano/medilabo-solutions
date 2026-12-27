package com.medilabo.assessment.controller;

import com.medilabo.assessment.dto.AssessmentDto;
import com.medilabo.assessment.exception.PatientNotFoundException;
import com.medilabo.assessment.exception.ServiceUnavailableException;
import com.medilabo.assessment.model.RiskLevel;
import com.medilabo.assessment.service.AssessmentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Démarre seulement la partie web (contrôleur et GlobalExceptionHandler), sans vrai serveur
@WebMvcTest(AssessmentController.class)
class AssessmentControllerTest {
    // Envoie de fausses requêtes HTTP au contrôleur
    @Autowired
    private MockMvc mockMvc;

    // Faux service, donné au contrôleur par Spring
    @MockitoBean
    private AssessmentService assessmentService;

    @Test
    void evaluateRisk_validPatient() throws Exception {
        when(assessmentService.evaluateRisk(1L)).thenReturn(new AssessmentDto(1L, RiskLevel.InDanger));

        mockMvc.perform(get("/api/assessments/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patId").value(1))
                .andExpect(jsonPath("$.riskLevel").value("InDanger"));
    }

    @Test
    void evaluateRisk_unknownPatient() throws Exception {
        when(assessmentService.evaluateRisk(999L)).thenThrow(new PatientNotFoundException(999L));

        mockMvc.perform(get("/api/assessments/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Patient introuvable : 999"));
    }

    @Test
    void evaluateRisk_invalidId() throws Exception {
        mockMvc.perform(get("/api/assessments/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Valeur invalide pour le paramètre patId : abc"));
    }

    @Test
    void evaluateRisk_notesUnavailable() throws Exception {
        // La cause est écrite dans les logs, elle ne doit pas être dans la réponse
        when(assessmentService.evaluateRisk(1L))
                .thenThrow(new ServiceUnavailableException("notes", new RuntimeException("Connexion refusée")));

        mockMvc.perform(get("/api/assessments/1"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").value("Service notes indisponible, réessayez plus tard"));
    }

    @Test
    void unknownUrl() throws Exception {
        mockMvc.perform(get("/api/inconnu"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Aucune ressource ne correspond à cette URL"));
    }

    @Test
    void methodNotAllowed() throws Exception {
        mockMvc.perform(post("/api/assessments/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.detail").value("La méthode POST n'est pas autorisée sur cette URL"));
    }
}
