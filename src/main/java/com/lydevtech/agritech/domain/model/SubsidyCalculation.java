package com.lydevtech.agritech.domain.model;

import java.math.BigDecimal;

/**
 * Detail financier accumule par le moteur au fil des regles appliquees.
 *
 * <p>Structure immuable : chaque regle produit une nouvelle instance plutot que
 * de muter la precedente. Deux calculs partant du meme etat donnent donc
 * toujours le meme resultat, ce qui rend chaque regle testable isolement.</p>
 *
 * <p>Tous les montants sont exprimes en XOF et stockes positivement, y compris
 * la penalite : c'est {@link #finalAmount()} qui porte le sens de chaque poste.</p>
 */
public record SubsidyCalculation(
        BigDecimal baseSubsidy,
        BigDecimal ecologicalBonus,
        BigDecimal underProductionPenalty,
        BigDecimal climateCompensation) {

    public static SubsidyCalculation empty() {
        return new SubsidyCalculation(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    public SubsidyCalculation withBaseSubsidy(BigDecimal amount) {
        return new SubsidyCalculation(amount, ecologicalBonus, underProductionPenalty, climateCompensation);
    }

    public SubsidyCalculation withEcologicalBonus(BigDecimal amount) {
        return new SubsidyCalculation(baseSubsidy, amount, underProductionPenalty, climateCompensation);
    }

    public SubsidyCalculation withUnderProductionPenalty(BigDecimal amount) {
        return new SubsidyCalculation(baseSubsidy, ecologicalBonus, amount, climateCompensation);
    }

    public SubsidyCalculation withClimateCompensation(BigDecimal amount) {
        return new SubsidyCalculation(baseSubsidy, ecologicalBonus, underProductionPenalty, amount);
    }

    /**
     * Subvention acquise avant decote : c'est l'assiette sur laquelle porte la
     * penalite de sous-production (Besoin 3).
     */
    public BigDecimal subtotalBeforePenalty() {
        return baseSubsidy.add(ecologicalBonus);
    }

    /** Montant finalement alloue a l'exploitation. */
    public BigDecimal finalAmount() {
        return subtotalBeforePenalty()
                .subtract(underProductionPenalty)
                .add(climateCompensation);
    }
}
