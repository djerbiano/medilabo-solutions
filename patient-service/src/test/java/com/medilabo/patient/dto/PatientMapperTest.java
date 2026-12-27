package com.medilabo.patient.dto;

import com.medilabo.patient.entity.Gender;
import com.medilabo.patient.entity.Patient;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PatientMapperTest {
    private final PatientMapper patientMapper = new PatientMapper();

    // De la base vers l'API : l'objet Gender devient une simple lettre, « F »
    @Test
    void toDto() {
        Gender gender = new Gender();
        gender.setCode('F');
        Patient patient = new Patient();
        patient.setId(1L);
        patient.setFirstName("Test");
        patient.setLastName("TestNone");
        patient.setBirthDate(LocalDate.of(1966, 12, 31));
        patient.setGender(gender);
        patient.setAddress("1 Brookside St");
        patient.setPhone("100-222-3333");

        PatientDto expected = new PatientDto(1L, "Test", "TestNone", LocalDate.of(1966, 12, 31), 'F',
                "1 Brookside St", "100-222-3333");
        assertEquals(expected, patientMapper.toDto(patient));
    }

    // De l'API vers la base : l'id du patient ne change pas, même si le DTO en contient un autre
    @Test
    void updateEntity() {
        Gender gender = new Gender();
        Patient patient = new Patient();
        patient.setId(1L);
        PatientDto dto = new PatientDto(99L, "Test", "TestNone", LocalDate.of(1966, 12, 31), 'F',
                "1 Brookside St", "100-222-3333");

        patientMapper.updateEntity(patient, dto, gender);

        assertEquals(1L, patient.getId());
        assertEquals("Test", patient.getFirstName());
        assertEquals("TestNone", patient.getLastName());
        assertEquals(LocalDate.of(1966, 12, 31), patient.getBirthDate());
        assertEquals(gender, patient.getGender());
        assertEquals("1 Brookside St", patient.getAddress());
        assertEquals("100-222-3333", patient.getPhone());
    }
}
