package com.lydevtech.agritech.domain.enums;

/**
 * Categorie reglementaire d'une culture, au sens du programme de souverainete
 * alimentaire (Besoin 1).
 *
 * <p>Le Ministere subventionne les cultures vivrieres a un taux par hectare
 * deux fois superieur a celui des cultures d'exportation. Le rapport exact
 * n'est pas fige ici : il est porte par la configuration.</p>
 */
public enum CropCategory {

    /** Cultures destinees a l'alimentation nationale (mil, sorgho, mais, riz). */
    VIVRIERE,

    /** Cultures de rente destinees a l'exportation (arachide, coton, anacarde). */
    EXPORTATION
}
