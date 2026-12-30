package com.medilabo.front.client;

import com.medilabo.front.dto.PatientDto;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PatientClientTest {
    // Indique à Spring en quoi transformer le JSON reçu : une liste de PatientDto (List<PatientDto>.class n'existe pas)
    private static final ParameterizedTypeReference<List<PatientDto>> PATIENT_LIST = new ParameterizedTypeReference<>() {
    };
    private static final PatientDto PATIENT =
            new PatientDto(1L, "Test", "TestNone", LocalDate.of(1966, 12, 31), 'F', null, null);

    // Faux RestClient : aucun appel réseau. RETURNS_DEEP_STUBS permet d'écrire get().uri()... dans when(...)
    private final RestClient restClient = mock(RestClient.class, RETURNS_DEEP_STUBS);
    private final PatientClient patientClient = new PatientClient(restClient);

    @Test
    void findAll() {
        List<PatientDto> patients = List.of(PATIENT);
        when(restClient.get().uri("/api/patients").retrieve().body(PATIENT_LIST)).thenReturn(patients);

        assertEquals(patients, patientClient.findAll());
    }

    // Le premier body = ce qu'on envoie, le deuxième = ce qu'on reçoit
    @Test
    void create() {
        when(restClient.post().uri("/api/patients").body(PATIENT).retrieve().body(PatientDto.class))
                .thenReturn(PATIENT);

        assertEquals(PATIENT, patientClient.create(PATIENT));
    }

    @Test
    void findById() {
        when(restClient.get().uri("/api/patients/{id}", 1L).retrieve().body(PatientDto.class)).thenReturn(PATIENT);

        assertEquals(PATIENT, patientClient.findById(1L));
    }

    @Test
    void update() {
        when(restClient.put().uri("/api/patients/{id}", 1L).body(PATIENT).retrieve().body(PatientDto.class))
                .thenReturn(PATIENT);

        assertEquals(PATIENT, patientClient.update(1L, PATIENT));
    }
}
