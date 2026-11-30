package com.medilabo.assessment.dto;

import java.time.LocalDate;

// Seuls les champs utiles au calcul du risque : le reste du JSON de patient-service est ignoré
public record PatientDto(
        Long id,
        LocalDate birthDate,
        Character gender) {
}
