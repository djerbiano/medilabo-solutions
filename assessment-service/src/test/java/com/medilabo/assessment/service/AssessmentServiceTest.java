package com.medilabo.assessment.service;

import com.medilabo.assessment.dto.NoteDto;
import com.medilabo.assessment.model.RiskLevel;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AssessmentServiceTest {
    // findRiskLevel et countTerms n'appellent aucun autre service : pas besoin des clients, d'où les deux null
    private final AssessmentService assessmentService = new AssessmentService(null, null);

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
}
