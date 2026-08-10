package com.lydevtech.agritech.domain.enums;

/**
 * Issue de l'instruction d'une declaration d'exploitation.
 */
public enum AllocationStatus {

    /** Fonds alloues, aucun controle prealable requis. */
    ACCORDEE,

    /**
     * Montant superieur au seuil de controle : les fonds sont geles tant que
     * l'Inspection Phytosanitaire n'a pas rendu ses conclusions (Besoin 5).
     */
    EN_ATTENTE_AUDIT
}
