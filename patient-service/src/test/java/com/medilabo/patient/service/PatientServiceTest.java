package com.medilabo.patient.service;

import com.medilabo.patient.dto.PatientDto;
import com.medilabo.patient.dto.PatientMapper;
import com.medilabo.patient.entity.Gender;
import com.medilabo.patient.entity.Patient;
import com.medilabo.patient.exception.GenderNotFoundException;
import com.medilabo.patient.exception.PatientAlreadyExistsException;
import com.medilabo.patient.exception.PatientNotFoundException;
import com.medilabo.patient.repository.GenderRepository;
import com.medilabo.patient.repository.PatientRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PatientServiceTest {
    private static final LocalDate BIRTH_DATE = LocalDate.of(1966, 12, 31);

    // Faux repositories : aucun accès à MySQL
    private final PatientRepository patientRepository = mock(PatientRepository.class);
    private final GenderRepository genderRepository = mock(GenderRepository.class);
    private final PatientService patientService =
            new PatientService(patientRepository, genderRepository, new PatientMapper());

    // Les données envoyées par l'utilisateur
    private final PatientDto dto = new PatientDto(null, "Test", "TestNone", BIRTH_DATE, 'F', "Nouvelle adresse", null);
    // Le patient déjà enregistré en base : il s'appelle Marie, pour ne pas le confondre avec le dto
    private final Patient patient = new Patient();

    @BeforeEach
    void setUp() {
        Gender gender = new Gender();
        gender.setCode('F');
        patient.setId(1L);
        patient.setFirstName("Marie");
        patient.setGender(gender);

        when(genderRepository.findByCode('F')).thenReturn(Optional.of(gender));
        // save rend le patient qu'il a reçu
        when(patientRepository.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void findAll() {
        when(patientRepository.findAll()).thenReturn(List.of(patient));

        List<PatientDto> patients = patientService.findAll();

        assertEquals(1, patients.size());
        assertEquals("Marie", patients.get(0).firstName());
    }

    @Test
    void findById_validPatient() {
        when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));

        assertEquals("Marie", patientService.findById(1L).firstName());
    }

    @Test
    void findById_unknownPatient() {
        when(patientRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(PatientNotFoundException.class, () -> patientService.findById(999L));
    }

    @Test
    void create_validPatient() {
        assertEquals(dto, patientService.create(dto));
        verify(patientRepository).save(any());
    }

    @Test
    void create_existingPatient() {
        when(patientRepository.existsByFirstNameAndLastNameAndBirthDate("Test", "TestNone", BIRTH_DATE))
                .thenReturn(true);

        assertThrows(PatientAlreadyExistsException.class, () -> patientService.create(dto));
        verify(patientRepository, never()).save(any());
    }

    @Test
    void create_unknownGender() {
        when(genderRepository.findByCode('F')).thenReturn(Optional.empty());

        assertThrows(GenderNotFoundException.class, () -> patientService.create(dto));
        verify(patientRepository, never()).save(any());
    }

    @Test
    void update_validPatient() {
        when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));

        PatientDto result = patientService.update(1L, dto);

        assertEquals(1L, result.id());
        assertEquals("Test", result.firstName());
        assertEquals("Nouvelle adresse", result.address());
        verify(patientRepository).save(patient);
    }

    @Test
    void update_unknownPatient() {
        when(patientRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(PatientNotFoundException.class, () -> patientService.update(999L, dto));
        verify(patientRepository, never()).save(any());
    }

    // Un autre patient (id différent de 1) a déjà le même prénom, le même nom et la même date de naissance
    @Test
    void update_existingPatient() {
        when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));
        when(patientRepository.existsByFirstNameAndLastNameAndBirthDateAndIdNot("Test", "TestNone", BIRTH_DATE, 1L))
                .thenReturn(true);

        assertThrows(PatientAlreadyExistsException.class, () -> patientService.update(1L, dto));
        verify(patientRepository, never()).save(any());
    }
}
