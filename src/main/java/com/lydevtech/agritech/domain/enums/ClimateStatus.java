package com.lydevtech.agritech.domain.enums;

/**
 * Etat climatique constate sur la zone d'exploitation, tel que publie par
 * l'Agence Nationale de Meteorologie (Besoin 4).
 *
 * <p>Les deux questions que le moteur pose a un etat climatique sont portees
 * par l'enum lui-meme, pour que les regles de calcul restent declaratives.</p>
 */
public enum ClimateStatus {

    /** Aucune anomalie declaree sur la campagne. */
    NORMAL,

    SECHERESSE_MODEREE,

    SECHERESSE_SEVERE,

    INONDATION,

    /**
     * L'agence n'a pas pu etre interrogee. Aucune catastrophe n'etant
     * <em>declaree</em>, le cas est traite comme une campagne normale.
     */
    INDISPONIBLE;

    /**
     * Une catastrophe naturelle declaree explique une sous-production : elle
     * annule la penalite du Besoin 3.
     */
    public boolean isDeclaredNaturalDisaster() {
        return this == SECHERESSE_MODEREE || this == SECHERESSE_SEVERE || this == INONDATION;
    }

    /**
     * Seule une secheresse severe ouvre droit au fonds d'urgence forfaitaire
     * du Besoin 4.
     */
    public boolean opensEmergencyFund() {
        return this == SECHERESSE_SEVERE;
    }
}
