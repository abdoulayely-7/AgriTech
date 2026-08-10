package com.lydevtech.agritech.domain.model;

import com.lydevtech.agritech.domain.enums.CropType;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Bilan de fin de saison depose par une exploitation, une fois valide et
 * converti depuis la couche DTO.
 *
 * <p>Objet immuable : le moteur de calcul ne modifie jamais la declaration qu'il
 * instruit. Les invariants indispensables au calcul (superficie strictement
 * positive, rendement non negatif) sont garantis a la construction, ce qui evite
 * aux regles de les revalider une a une.</p>
 *
 * @param cultivatedArea superficie cultivee, en hectares
 * @param declaredYield production totale declaree sur la campagne, en kilogrammes
 * @param organicCertification certification biologique detenue, ou {@code null}
 */
public record FarmDeclaration(
        String farmerRegistrationNumber,
        String farmerName,
        String region,
        CropType cropType,
        BigDecimal cultivatedArea,
        BigDecimal declaredYield,
        OrganicCertification organicCertification,
        LocalDate declarationDate) {

    private static final int YIELD_SCALE = 2;

    public FarmDeclaration {
        Objects.requireNonNull(farmerRegistrationNumber, "Le numero d'immatriculation est obligatoire");
        Objects.requireNonNull(region, "La region est obligatoire");
        Objects.requireNonNull(cropType, "Le type de culture est obligatoire");
        Objects.requireNonNull(cultivatedArea, "La superficie cultivee est obligatoire");
        Objects.requireNonNull(declaredYield, "Le rendement declare est obligatoire");
        Objects.requireNonNull(declarationDate, "La date de declaration est obligatoire");

        if (cultivatedArea.signum() <= 0) {
            throw new IllegalArgumentException("La superficie cultivee doit etre strictement positive");
        }
        if (declaredYield.signum() < 0) {
            throw new IllegalArgumentException("Le rendement declare ne peut pas etre negatif");
        }
    }

    /**
     * Rendement ramene a l'hectare, en kg/ha : c'est cette grandeur, et non la
     * production brute, que le Ministere compare a son seuil critique (Besoin 3).
     */
    public BigDecimal yieldPerHectare() {
        return declaredYield.divide(cultivatedArea, YIELD_SCALE, RoundingMode.HALF_UP);
    }

    /** Vrai si l'exploitation est certifiee biologique a la date de sa declaration. */
    public boolean hasValidOrganicCertification() {
        return certification().filter(c -> c.isValidOn(declarationDate)).isPresent();
    }

    public Optional<OrganicCertification> certification() {
        return Optional.ofNullable(organicCertification);
    }
}
