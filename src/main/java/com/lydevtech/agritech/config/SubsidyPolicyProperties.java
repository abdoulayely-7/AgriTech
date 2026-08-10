package com.lydevtech.agritech.config;

import com.lydevtech.agritech.domain.enums.CropType;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;

/**
 * Parametres du bareme de subvention, tels que fixes par le Ministere.
 *
 * <p>La legislation agricole change a chaque campagne : aucun de ces montants
 * n'a sa place dans le code. Les faire porter par la configuration permet de
 * reviser un taux ou un seuil sans recompiler ni retester le moteur.</p>
 *
 * @param exportCropRatePerHectare taux de reference des cultures d'exportation, en XOF/ha
 * @param stapleCropRateMultiplier multiplicateur applique aux cultures vivrieres (Besoin 1)
 * @param organicBonusRate taux de bonification biologique, ex. 0.15 pour 15% (Besoin 2)
 * @param underProductionPenaltyRate taux de decote pour sous-production, ex. 0.50 (Besoin 3)
 * @param droughtEmergencyFund fonds d'urgence forfaitaire en cas de secheresse severe (Besoin 4)
 * @param auditThreshold montant au-dela duquel un controle sur site est obligatoire (Besoin 5)
 * @param criticalYieldPerHectare seuil critique de rendement par culture, en kg/ha (Besoin 3)
 */
@ConfigurationProperties(prefix = "agritech.subsidy")
public record SubsidyPolicyProperties(
        BigDecimal exportCropRatePerHectare,
        BigDecimal stapleCropRateMultiplier,
        BigDecimal organicBonusRate,
        BigDecimal underProductionPenaltyRate,
        BigDecimal droughtEmergencyFund,
        BigDecimal auditThreshold,
        Map<CropType, BigDecimal> criticalYieldPerHectare) {

    public SubsidyPolicyProperties {
        Objects.requireNonNull(exportCropRatePerHectare, "agritech.subsidy.export-crop-rate-per-hectare est requis");
        Objects.requireNonNull(stapleCropRateMultiplier, "agritech.subsidy.staple-crop-rate-multiplier est requis");
        Objects.requireNonNull(organicBonusRate, "agritech.subsidy.organic-bonus-rate est requis");
        Objects.requireNonNull(underProductionPenaltyRate, "agritech.subsidy.under-production-penalty-rate est requis");
        Objects.requireNonNull(droughtEmergencyFund, "agritech.subsidy.drought-emergency-fund est requis");
        Objects.requireNonNull(auditThreshold, "agritech.subsidy.audit-threshold est requis");
        criticalYieldPerHectare = criticalYieldPerHectare == null ? Map.of() : Map.copyOf(criticalYieldPerHectare);
    }

    /**
     * Taux de subvention applicable a une culture : les vivrieres beneficient du
     * taux d'exportation multiplie par {@code stapleCropRateMultiplier}.
     */
    public BigDecimal ratePerHectare(CropType cropType) {
        return cropType.isStapleCrop()
                ? exportCropRatePerHectare.multiply(stapleCropRateMultiplier)
                : exportCropRatePerHectare;
    }

    /**
     * Seuil critique de rendement pour une culture. Une culture sans seuil publie
     * ne peut pas etre sous-productive : elle renvoie zero.
     */
    public BigDecimal criticalYieldFor(CropType cropType) {
        return criticalYieldPerHectare.getOrDefault(cropType, BigDecimal.ZERO);
    }
}
