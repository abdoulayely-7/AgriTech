package com.lydevtech.agritech.domain.model;

import com.lydevtech.agritech.domain.enums.AllocationStatus;
import com.lydevtech.agritech.domain.enums.ClimateStatus;

import java.math.BigDecimal;
import java.util.List;

/**
 * Decision d'octroi rendue pour une declaration : le detail financier complet,
 * l'etat climatique retenu et, le cas echeant, la reference du controle
 * declenche aupres de l'Inspection Phytosanitaire.
 *
 * @param appliedRules libelles des regles effectivement appliquees, pour que
 *                     l'agriculteur et l'auditeur puissent refaire le calcul
 */
public record SubsidyResult(
        String farmerRegistrationNumber,
        AllocationStatus status,
        ClimateStatus climateStatus,
        BigDecimal baseSubsidy,
        BigDecimal ecologicalBonus,
        BigDecimal underProductionPenalty,
        BigDecimal climateCompensation,
        BigDecimal finalAmount,
        String auditReference,
        List<String> appliedRules) {

    public SubsidyResult {
        appliedRules = List.copyOf(appliedRules);
    }

    public boolean isPendingAudit() {
        return status == AllocationStatus.EN_ATTENTE_AUDIT;
    }
}
