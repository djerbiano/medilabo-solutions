package com.medilabo.assessment.client;

import com.medilabo.assessment.dto.PatientDto;
import com.medilabo.assessment.exception.PatientNotFoundException;
import com.medilabo.assessment.exception.ServiceUnavailableException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PatientClientTest {
    // Faux RestClient : aucun appel réseau. RETURNS_DEEP_STUBS permet d'écrire get().uri()... dans when(...)
    private final RestClient restClient = mock(RestClient.class, RETURNS_DEEP_STUBS);
    private final PatientClient patientClient = new PatientClient(restClient);

    @Test
    void findById_validPatient() {
        PatientDto patient = new PatientDto(1L, LocalDate.of(1966, 12, 31), 'F');
        when(restClient.get().uri("/api/patients/{id}", 1L).retrieve().body(PatientDto.class)).thenReturn(patient);

        assertEquals(patient, patientClient.findById(1L));
    }

    // patient-service répond 404
    @Test
    void findById_unknownPatient() {
        when(restClient.get().uri("/api/patients/{id}", 999L).retrieve().body(PatientDto.class))
                .thenThrow(HttpClientErrorException.create(HttpStatus.NOT_FOUND, "", null, null, null));

        assertThrows(PatientNotFoundException.class, () -> patientClient.findById(999L));
    }

    // patient-service est arrêté
    @Test
    void findById_serviceUnavailable() {
        when(restClient.get().uri("/api/patients/{id}", 1L).retrieve().body(PatientDto.class))
                .thenThrow(new ResourceAccessException("Connexion refusée"));

        assertThrows(ServiceUnavailableException.class, () -> patientClient.findById(1L));
    }
}
