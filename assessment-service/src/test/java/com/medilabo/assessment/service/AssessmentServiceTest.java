package com.medilabo.assessment.service;

import com.medilabo.assessment.client.NoteClient;
import com.medilabo.assessment.client.PatientClient;
import com.medilabo.assessment.dto.AssessmentDto;
import com.medilabo.assessment.dto.NoteDto;
import com.medilabo.assessment.dto.PatientDto;
import com.medilabo.assessment.exception.PatientNotFoundException;
import com.medilabo.assessment.exception.ServiceUnavailableException;
import com.medilabo.assessment.model.RiskLevel;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AssessmentServiceTest {
    // Faux clients : ils ne font aucun appel réseau et répondent ce qu'on leur dit avec when(...)
    private final PatientClient patientClient = mock(PatientClient.class);
    private final NoteClient noteClient = mock(NoteClient.class);
    private final AssessmentService assessmentService = new AssessmentService(patientClient, noteClient);

    // Le risque change à certains nombres de termes (ex. 3 et 5 pour un homme de moins de 30 ans).
    // On teste le nombre juste avant le changement (2 et 4) et le nombre où il change (3 et 5).

    @Test
    void findRiskLevel_manUnder30() {
        assertEquals(RiskLevel.None, assessmentService.findRiskLevel(29, 'M', 0));
        assertEquals(RiskLevel.None, assessmentService.findRiskLevel(29, 'M', 2));
        assertEquals(RiskLevel.InDanger, assessmentService.findRiskLevel(29, 'M', 3));
        assertEquals(RiskLevel.InDanger, assessmentService.findRiskLevel(29, 'M', 4));
        assertEquals(RiskLevel.EarlyOnset, assessmentService.findRiskLevel(29, 'M', 5));
    }

    @Test
    void findRiskLevel_womanUnder30() {
        assertEquals(RiskLevel.None, assessmentService.findRiskLevel(29, 'F', 0));
        assertEquals(RiskLevel.None, assessmentService.findRiskLevel(29, 'F', 3));
        assertEquals(RiskLevel.InDanger, assessmentService.findRiskLevel(29, 'F', 4));
        assertEquals(RiskLevel.InDanger, assessmentService.findRiskLevel(29, 'F', 6));
        assertEquals(RiskLevel.EarlyOnset, assessmentService.findRiskLevel(29, 'F', 7));
    }

    // 30 ans pile : le patient est dans le groupe « 30 ans et plus »
    @Test
    void findRiskLevel_30AndOver() {
        assertEquals(RiskLevel.None, assessmentService.findRiskLevel(30, 'M', 0));
        assertEquals(RiskLevel.None, assessmentService.findRiskLevel(30, 'M', 1));
        assertEquals(RiskLevel.Borderline, assessmentService.findRiskLevel(30, 'M', 2));
        assertEquals(RiskLevel.Borderline, assessmentService.findRiskLevel(30, 'M', 5));
        assertEquals(RiskLevel.InDanger, assessmentService.findRiskLevel(30, 'M', 6));
        assertEquals(RiskLevel.InDanger, assessmentService.findRiskLevel(30, 'M', 7));
        assertEquals(RiskLevel.EarlyOnset, assessmentService.findRiskLevel(30, 'M', 8));
    }

    @Test
    void countTerms_noNotes() {
        assertEquals(0, assessmentService.countTerms(List.of()));
    }

    @Test
    void countTerms_noTriggerTerm() {
        List<NoteDto> notes = List.of(new NoteDto("Le patient se sent très bien"));

        assertEquals(0, assessmentService.countTerms(notes));
    }

    // Les 11 termes du sujet : s'il en manque un dans le code, le résultat n'est plus 11
    @Test
    void countTerms_allTerms() {
        List<NoteDto> notes = List.of(
                new NoteDto("Hémoglobine A1C, Microalbumine, Taille, Poids, Fumeur, Anormal"),
                new NoteDto("Cholestérol, Vertige, Rechute, Réaction, Anticorps"));

        assertEquals(11, assessmentService.countTerms(notes));
    }

    @Test
    void countTerms_ignoresCase() {
        List<NoteDto> notes = List.of(new NoteDto("POIDS stable, RÉACTION aux médicaments"));

        assertEquals(2, assessmentService.countTerms(notes));
    }

    @Test
    void countTerms_sameTermInTwoNotes() {
        List<NoteDto> notes = List.of(new NoteDto("Poids stable"), new NoteDto("Poids en hausse"));

        assertEquals(1, assessmentService.countTerms(notes));
    }

    // « Fumeur, Fumeuse » : un seul terme dans le sujet
    @Test
    void countTerms_smoker() {
        assertEquals(1, assessmentService.countTerms(List.of(new NoteDto("Patient fumeur"))));
        assertEquals(1, assessmentService.countTerms(List.of(new NoteDto("Patiente fumeuse"))));
        assertEquals(1, assessmentService.countTerms(List.of(new NoteDto("Fumeur, sa femme est fumeuse"))));
    }

    // \u0301 est l'accent aigu seul : « e » + accent s'affiche « é », comme dans un texte copié depuis un PDF
    @Test
    void countTerms_accentInTwoCharacters() {
        List<NoteDto> notes = List.of(new NoteDto("Re\u0301action aux médicaments"));

        assertEquals(1, assessmentService.countTerms(notes));
    }

    @Test
    void evaluateRisk_returnsRiskLevel() {
        // Un homme de 25 ans avec 3 termes
        PatientDto patient = new PatientDto(1L, LocalDate.now().minusYears(25), 'M');
        when(patientClient.findById(1L)).thenReturn(patient);
        when(noteClient.findByPatId(1L)).thenReturn(List.of(new NoteDto("Poids, Taille, Vertige")));

        AssessmentDto result = assessmentService.evaluateRisk(1L);

        assertEquals(1L, result.patId());
        assertEquals(RiskLevel.InDanger, result.riskLevel());
    }

    // Avec 5 termes, un homme est EarlyOnset avant 30 ans et Borderline à partir de 30 ans
    @Test
    void evaluateRisk_30thBirthday() {
        LocalDate birthday30Today = LocalDate.now().minusYears(30);
        LocalDate birthday30Tomorrow = birthday30Today.plusDays(1);
        when(patientClient.findById(1L)).thenReturn(new PatientDto(1L, birthday30Today, 'M'));
        when(patientClient.findById(2L)).thenReturn(new PatientDto(2L, birthday30Tomorrow, 'M'));
        List<NoteDto> notes = List.of(new NoteDto("Poids, Taille, Vertige, Rechute, Anticorps"));
        when(noteClient.findByPatId(1L)).thenReturn(notes);
        when(noteClient.findByPatId(2L)).thenReturn(notes);

        assertEquals(RiskLevel.Borderline, assessmentService.evaluateRisk(1L).riskLevel());
        assertEquals(RiskLevel.EarlyOnset, assessmentService.evaluateRisk(2L).riskLevel());
    }

    @Test
    void evaluateRisk_unknownPatient() {
        when(patientClient.findById(999L)).thenThrow(new PatientNotFoundException(999L));

        assertThrows(PatientNotFoundException.class, () -> assessmentService.evaluateRisk(999L));

        // Patient inconnu : on ne demande pas ses notes
        verify(noteClient, never()).findByPatId(999L);
    }

    // Notes indisponibles : une erreur, jamais un niveau de risque calculé sans les notes
    @Test
    void evaluateRisk_notesUnavailable() {
        when(patientClient.findById(1L)).thenReturn(new PatientDto(1L, LocalDate.now().minusYears(25), 'M'));
        when(noteClient.findByPatId(1L)).thenThrow(new ServiceUnavailableException("notes", null));

        assertThrows(ServiceUnavailableException.class, () -> assessmentService.evaluateRisk(1L));
    }
}
