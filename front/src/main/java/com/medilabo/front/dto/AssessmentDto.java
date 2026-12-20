package com.medilabo.front.dto;

// riskLevel vaut None, Borderline, InDanger ou EarlyOnset
public record AssessmentDto(Long patId, String riskLevel) {
}
