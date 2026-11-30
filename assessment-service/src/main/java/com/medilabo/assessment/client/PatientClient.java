package com.medilabo.assessment.client;

import com.medilabo.assessment.dto.PatientDto;
import com.medilabo.assessment.exception.PatientNotFoundException;
import com.medilabo.assessment.exception.ServiceUnavailableException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class PatientClient {
    private final RestClient restClient;

    // Deux RestClient existent : @Qualifier indique lequel utiliser
    public PatientClient(@Qualifier("patientRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public PatientDto findById(Long patId) {
        try {
            return restClient.get()
                    .uri("/api/patients/{id}", patId)
                    .retrieve()
                    .body(PatientDto.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new PatientNotFoundException(patId);
        } catch (RestClientException e) {
            throw new ServiceUnavailableException("patient", e);
        }
    }
}
