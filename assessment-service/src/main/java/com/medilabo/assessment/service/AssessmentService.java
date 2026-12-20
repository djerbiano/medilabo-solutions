package com.medilabo.assessment.service;

import com.medilabo.assessment.client.NoteClient;
import com.medilabo.assessment.client.PatientClient;
import com.medilabo.assessment.dto.AssessmentDto;
import com.medilabo.assessment.dto.NoteDto;
import com.medilabo.assessment.dto.PatientDto;
import com.medilabo.assessment.model.RiskLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AssessmentService {
    // Termes du sujet, en minuscules. « Fumeur, Fumeuse » est traité à part.
    // contains cherche une suite de lettres : « vertige » trouve aussi « vertiges », « anormal » trouve aussi « anormale ».
    private static final List<String> TRIGGER_TERMS = List.of(
            "hémoglobine a1c", "microalbumine", "taille", "poids", "anormal",
            "cholestérol", "vertige", "rechute", "réaction", "anticorps");

    private final PatientClient patientClient;
    private final NoteClient noteClient;

    public AssessmentDto evaluateRisk(Long patId) {
        // Patient inconnu : exception ici, notes-service n'est pas appelé
        PatientDto patient = patientClient.findById(patId);
        List<NoteDto> notes = noteClient.findByPatId(patId);

        int age = Period.between(patient.birthDate(), LocalDate.now()).getYears();
        int termCount = countTerms(notes);

        return new AssessmentDto(patId, findRiskLevel(age, patient.gender(), termCount));
    }

    // Chaque terme compte une seule fois, même s'il apparaît dans plusieurs notes
    int countTerms(List<NoteDto> notes) {
        // Toutes les notes dans un seul texte en minuscules : « Réaction » et « réaction » sont pareils
        StringBuilder allNotes = new StringBuilder();
        for (NoteDto note : notes) {
            allNotes.append(note.content().toLowerCase()).append("\n");
        }
        // Un « é » peut être enregistré de deux façons : « é » (1 caractère) ou « e » + accent (2 caractères,
        // par exemple dans un texte copié depuis un PDF). À l'écran c'est pareil, mais contains ne trouve pas le terme.
        // Normalizer remet tous les accents en 1 caractère (forme NFC), comme dans TRIGGER_TERMS.
        String text = Normalizer.normalize(allNotes.toString(), Normalizer.Form.NFC);

        int count = 0;
        for (String term : TRIGGER_TERMS) {
            if (text.contains(term)) {
                count++;
            }
        }
        // « Fumeur, Fumeuse » : un seul terme dans le sujet
        if (text.contains("fumeur") || text.contains("fumeuse")) {
            count++;
        }
        return count;
    }

    // Seuils lus comme « à partir de » ; None si aucun autre niveau n'est atteint
    RiskLevel findRiskLevel(int age, Character gender, int termCount) {
        if (age >= 30) {
            if (termCount >= 8) {
                return RiskLevel.EarlyOnset;
            }
            if (termCount >= 6) {
                return RiskLevel.InDanger;
            }
            if (termCount >= 2) {
                return RiskLevel.Borderline;
            }
            return RiskLevel.None;
        }

        if (gender == 'M') {
            if (termCount >= 5) {
                return RiskLevel.EarlyOnset;
            }
            if (termCount >= 3) {
                return RiskLevel.InDanger;
            }
            return RiskLevel.None;
        }

        // Femme de moins de 30 ans
        if (termCount >= 7) {
            return RiskLevel.EarlyOnset;
        }
        if (termCount >= 4) {
            return RiskLevel.InDanger;
        }
        return RiskLevel.None;
    }
}
