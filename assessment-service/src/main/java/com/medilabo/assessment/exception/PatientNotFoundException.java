package com.medilabo.assessment.exception;

public class PatientNotFoundException extends RuntimeException {
    public PatientNotFoundException(Long patId) {
        super("Patient introuvable : " + patId);
    }
}
