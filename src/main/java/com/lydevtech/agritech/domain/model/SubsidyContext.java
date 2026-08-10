package com.lydevtech.agritech.domain.model;

import com.lydevtech.agritech.domain.enums.ClimateStatus;

import java.util.Objects;

/**
 * Tout ce dont une regle de calcul a besoin pour se prononcer : la declaration
 * instruite et l'etat climatique renvoye par l'agence meteorologique.
 *
 * <p>Regrouper ces deux donnees evite d'ajouter un parametre a la signature de
 * toutes les regles chaque fois qu'une nouvelle source externe est branchee.</p>
 */
public record SubsidyContext(FarmDeclaration declaration, ClimateStatus climateStatus) {

    public SubsidyContext {
        Objects.requireNonNull(declaration, "La declaration est obligatoire");
        Objects.requireNonNull(climateStatus, "L'etat climatique est obligatoire");
    }
}
