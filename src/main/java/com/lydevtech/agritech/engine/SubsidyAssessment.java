package com.lydevtech.agritech.engine;

import com.lydevtech.agritech.domain.model.SubsidyCalculation;

import java.util.List;

/**
 * Sortie du moteur : le detail financier et la trace des regles retenues.
 *
 * <p>La trace n'est pas du confort : une subvention publique doit pouvoir etre
 * justifiee poste par poste devant l'agriculteur comme devant l'auditeur.</p>
 */
public record SubsidyAssessment(SubsidyCalculation calculation, List<String> appliedRules) {

    public SubsidyAssessment {
        appliedRules = List.copyOf(appliedRules);
    }
}
