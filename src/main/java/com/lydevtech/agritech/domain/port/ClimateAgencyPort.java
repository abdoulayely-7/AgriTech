package com.lydevtech.agritech.domain.port;

import com.lydevtech.agritech.domain.enums.ClimateStatus;

/**
 * Port sortant vers l'Agence Nationale de Meteorologie (Besoin 4).
 *
 * <p>Le moteur depend de cette abstraction, jamais du client HTTP : la source
 * des donnees climatiques peut changer (autre agence, cache, fichier de
 * secours) sans qu'une seule regle de calcul soit modifiee.</p>
 */
public interface ClimateAgencyPort {

    /**
     * Etat climatique constate sur une region pour la campagne en cours.
     *
     * <p>L'implementation ne propage jamais d'erreur reseau : une agence
     * injoignable renvoie {@link ClimateStatus#INDISPONIBLE}. Une subvention ne
     * doit pas echouer parce qu'un systeme tiers est hors service.</p>
     */
    ClimateStatus fetchClimateStatus(String region);
}
