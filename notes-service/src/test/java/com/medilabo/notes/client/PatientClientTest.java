package com.medilabo.notes.client;

import com.medilabo.notes.exception.PatientNotFoundException;
import com.medilabo.notes.exception.PatientServiceUnavailableException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PatientClientTest {
    // Faux RestClient : aucun appel réseau. RETURNS_DEEP_STUBS permet d'écrire get().uri()... dans when(...)
    private final RestClient restClient = mock(RestClient.class, RETURNS_DEEP_STUBS);
    private final PatientClient patientClient = new PatientClient(restClient);

    // patient-service répond 200 : le patient existe.
    // toBodilessEntity = « réponse sans son contenu » : on veut seulement savoir si le patient existe,
    // donc PatientClient ne lit pas le JSON. Ici, la fausse réponse est un 200 vide.
    // assertDoesNotThrow = le contraire de assertThrows : le test échoue si une exception est lancée.
    // checkPatientExists ne rend rien (void) : « pas d'exception » veut dire « le patient existe ».
    @Test
    void checkPatientExists_validPatient() {
        when(restClient.get().uri("/api/patients/{id}", 1L).retrieve().toBodilessEntity())
                .thenReturn(ResponseEntity.ok().build());

        assertDoesNotThrow(() -> patientClient.checkPatientExists(1L));
    }

    // patient-service répond 404
    @Test
    void checkPatientExists_unknownPatient() {
        when(restClient.get().uri("/api/patients/{id}", 999L).retrieve().toBodilessEntity())
                .thenThrow(HttpClientErrorException.create(HttpStatus.NOT_FOUND, "", null, null, null));

        assertThrows(PatientNotFoundException.class, () -> patientClient.checkPatientExists(999L));
    }

    // patient-service est arrêté
    @Test
    void checkPatientExists_serviceUnavailable() {
        when(restClient.get().uri("/api/patients/{id}", 1L).retrieve().toBodilessEntity())
                .thenThrow(new ResourceAccessException("Connexion refusée"));

        assertThrows(PatientServiceUnavailableException.class, () -> patientClient.checkPatientExists(1L));
    }
}
