package com.lydevtech.agritech.domain.enums;

/**
 * Cultures eligibles au programme de subvention agricole.
 *
 * <p>Une culture ne porte que sa categorie reglementaire : ni montant, ni seuil.
 * Les bareme et seuils de rendement relevent de la loi de finances et changent
 * chaque campagne ; ils sont donc externalises dans la configuration
 * ({@link com.lydevtech.agritech.config.SubsidyPolicyProperties}) plutot que
 * codes en dur ici.</p>
 */
public enum CropType {

    MIL(CropCategory.VIVRIERE),
    SORGHO(CropCategory.VIVRIERE),
    MAIS(CropCategory.VIVRIERE),
    RIZ(CropCategory.VIVRIERE),

    ARACHIDE(CropCategory.EXPORTATION),
    COTON(CropCategory.EXPORTATION),
    ANACARDE(CropCategory.EXPORTATION);

    private final CropCategory category;

    CropType(CropCategory category) {
        this.category = category;
    }

    public CropCategory getCategory() {
        return category;
    }

    public boolean isStapleCrop() {
        return category == CropCategory.VIVRIERE;
    }
}
