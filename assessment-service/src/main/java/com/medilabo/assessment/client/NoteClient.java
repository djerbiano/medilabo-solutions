package com.medilabo.assessment.client;

import com.medilabo.assessment.dto.NoteDto;
import com.medilabo.assessment.exception.PatientNotFoundException;
import com.medilabo.assessment.exception.ServiceUnavailableException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;

@Component
public class NoteClient {
    private final RestClient restClient;

    // Deux RestClient existent : @Qualifier indique lequel utiliser
    public NoteClient(@Qualifier("notesRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public List<NoteDto> findByPatId(Long patId) {
        try {
            return restClient.get()
                    .uri("/api/notes/patient/{patId}", patId)
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<NoteDto>>() {
                    });
        } catch (HttpClientErrorException.NotFound e) {
            // notes-service vérifie lui aussi que le patient existe
            throw new PatientNotFoundException(patId);
        } catch (RestClientException e) {
            throw new ServiceUnavailableException("notes", e);
        }
    }
}
