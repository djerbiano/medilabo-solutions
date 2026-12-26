package com.medilabo.assessment.service;

import com.medilabo.assessment.model.RiskLevel;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AssessmentServiceTest {
    // findRiskLevel n'appelle aucun autre service : pas besoin des clients, d'où les deux null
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
}
