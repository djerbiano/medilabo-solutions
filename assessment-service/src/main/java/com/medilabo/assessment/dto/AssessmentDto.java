package com.medilabo.assessment.dto;

import com.medilabo.assessment.model.RiskLevel;

public record AssessmentDto(
        Long patId,
        RiskLevel riskLevel) {
}
