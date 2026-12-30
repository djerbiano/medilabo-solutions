package com.medilabo.front.client;

import com.medilabo.front.dto.AssessmentDto;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AssessmentClientTest {
    // Faux RestClient : aucun appel réseau. RETURNS_DEEP_STUBS permet d'écrire get().uri()... dans when(...)
    private final RestClient restClient = mock(RestClient.class, RETURNS_DEEP_STUBS);
    private final AssessmentClient assessmentClient = new AssessmentClient(restClient);

    @Test
    void findByPatId() {
        AssessmentDto assessment = new AssessmentDto(1L, "None");
        when(restClient.get().uri("/api/assessments/{patId}", 1L).retrieve().body(AssessmentDto.class))
                .thenReturn(assessment);

        assertEquals(assessment, assessmentClient.findByPatId(1L));
    }
}
