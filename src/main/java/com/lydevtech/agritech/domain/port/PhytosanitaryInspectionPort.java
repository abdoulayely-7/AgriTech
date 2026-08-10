package com.lydevtech.agritech.domain.port;

import com.lydevtech.agritech.domain.model.FarmDeclaration;

import java.math.BigDecimal;

/**
 * Port sortant vers l'Inspection Phytosanitaire (Besoin 5).
 */
public interface PhytosanitaryInspectionPort {

    /**
     * Notifie l'Inspection Phytosanitaire pour declencher un controle sur site.
     *
     * <p>Contrairement a l'agence meteorologique, une indisponibilite est ici
     * bloquante : le Ministere ne peut pas engager des fonds au-dela du seuil
     * sans que le controle soit effectivement enregistre.</p>
     *
     * @param requestedAmount montant dont l'allocation declenche le controle
     * @return la reference du dossier de controle ouvert
     */
    String requestOnSiteInspection(FarmDeclaration declaration, BigDecimal requestedAmount, String reason);
}
