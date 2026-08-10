package com.lydevtech.agritech.service;

import com.lydevtech.agritech.domain.enums.AllocationStatus;
import com.lydevtech.agritech.domain.enums.ClimateStatus;
import com.lydevtech.agritech.domain.exception.BusinessException;
import com.lydevtech.agritech.domain.model.FarmDeclaration;
import com.lydevtech.agritech.domain.model.SubsidyCalculation;
import com.lydevtech.agritech.domain.model.SubsidyContext;
import com.lydevtech.agritech.domain.model.SubsidyResult;
import com.lydevtech.agritech.domain.port.ClimateAgencyPort;
import com.lydevtech.agritech.domain.port.PhytosanitaryInspectionPort;
import com.lydevtech.agritech.engine.SubsidyAssessment;
import com.lydevtech.agritech.engine.SubsidyCalculationEngine;
import com.lydevtech.agritech.policy.FraudAuditPolicy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Instruction d'une declaration de fin de saison.
 *
 * <p>Chef d'orchestre, et rien de plus : il collecte la donnee climatique
 * externe (Besoin 4), delegue le calcul au moteur (Besoins 1 a 4), puis
 * applique la decision de controle (Besoin 5). Aucun montant n'est calcule
 * ici.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FarmSubsidyService {

    private final ClimateAgencyPort climateAgency;
    private final PhytosanitaryInspectionPort phytosanitaryInspection;
    private final SubsidyCalculationEngine calculationEngine;
    private final FraudAuditPolicy fraudAuditPolicy;

    public SubsidyResult instruct(FarmDeclaration declaration) {
        log.info("Instruction de la declaration {} : {} ha de {} en region {}",
                declaration.farmerRegistrationNumber(), declaration.cultivatedArea(),
                declaration.cropType(), declaration.region());

        rejectFutureDeclaration(declaration);

        ClimateStatus climateStatus = climateAgency.fetchClimateStatus(declaration.region());
        SubsidyAssessment assessment = calculationEngine.assess(new SubsidyContext(declaration, climateStatus));
        BigDecimal finalAmount = assessment.calculation().finalAmount();

        if (!fraudAuditPolicy.requiresOnSiteAudit(finalAmount)) {
            log.info("Declaration {} : {} XOF alloues", declaration.farmerRegistrationNumber(), finalAmount);
            return toResult(declaration, climateStatus, assessment, AllocationStatus.ACCORDEE, null);
        }

        String reason = fraudAuditPolicy.auditReason(finalAmount);
        String auditReference = phytosanitaryInspection.requestOnSiteInspection(declaration, finalAmount, reason);
        log.info("Declaration {} placee en attente d'audit, controle {} : {}",
                declaration.farmerRegistrationNumber(), auditReference, reason);

        return toResult(declaration, climateStatus, assessment, AllocationStatus.EN_ATTENTE_AUDIT, auditReference);
    }

    /**
     * Une campagne non encore achevee ne peut pas etre soldee. Cette regle vit
     * dans le domaine et non dans la validation du payload : le contrat OpenAPI
     * sait exprimer un format de date, pas une date « pas encore arrivee ».
     */
    private void rejectFutureDeclaration(FarmDeclaration declaration) {
        if (declaration.declarationDate().isAfter(LocalDate.now())) {
            throw new BusinessException("DATE_DECLARATION_FUTURE",
                    "La date de declaration ne peut pas etre future");
        }
    }

    private SubsidyResult toResult(FarmDeclaration declaration, ClimateStatus climateStatus,
                                   SubsidyAssessment assessment, AllocationStatus status,
                                   String auditReference) {
        SubsidyCalculation calculation = assessment.calculation();

        return new SubsidyResult(
                declaration.farmerRegistrationNumber(),
                status,
                climateStatus,
                calculation.baseSubsidy(),
                calculation.ecologicalBonus(),
                calculation.underProductionPenalty(),
                calculation.climateCompensation(),
                calculation.finalAmount(),
                auditReference,
                assessment.appliedRules());
    }
}
