package com.medilabo.patient.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PatientDtoTest {

    // « Test » et «  Test  » doivent être le même patient : les espaces autour du nom sont retirés
    @Test
    void namesAreTrimmed() {
        PatientDto dto = new PatientDto(null, "  Test ", " TestNone  ", null, null, null, null);

        assertEquals("Test", dto.firstName());
        assertEquals("TestNone", dto.lastName());
    }

    // Nom absent : pas d'erreur ici, c'est @NotBlank qui répondra « Le nom est obligatoire »
    @Test
    void missingNames() {
        PatientDto dto = new PatientDto(null, null, null, null, null, null, null);

        assertNull(dto.firstName());
        assertNull(dto.lastName());
    }
}
