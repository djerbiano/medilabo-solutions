package com.medilabo.front.client;

import com.medilabo.front.dto.AssessmentDto;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class AssessmentClient {
    private final RestClient restClient;

    public AssessmentClient(RestClient restClient) {
        this.restClient = restClient;
    }

    public AssessmentDto findByPatId(Long patId) {
        return restClient.get()
                .uri("/api/assessments/{patId}", patId)
                .retrieve()
                .body(AssessmentDto.class);
    }
}
