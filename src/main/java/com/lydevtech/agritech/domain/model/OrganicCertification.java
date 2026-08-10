package com.lydevtech.agritech.domain.model;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Certification "Agriculture Biologique" detenue par une exploitation (Besoin 2).
 *
 * <p>Une certification perimee ne vaut pas certification : c'est l'objet lui-meme
 * qui repond a la question de sa validite, pas la regle de calcul.</p>
 *
 * @param reference numero de certificat delivre par l'organisme certificateur
 * @param validUntil dernier jour de validite (inclus)
 */
public record OrganicCertification(String reference, LocalDate validUntil) {

    public OrganicCertification {
        Objects.requireNonNull(reference, "La reference du certificat est obligatoire");
        Objects.requireNonNull(validUntil, "La date de fin de validite est obligatoire");
    }

    /** Vrai si le certificat couvre encore la date consideree. */
    public boolean isValidOn(LocalDate date) {
        return !date.isAfter(validUntil);
    }
}
