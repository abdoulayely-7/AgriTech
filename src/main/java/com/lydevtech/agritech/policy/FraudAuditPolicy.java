package com.lydevtech.agritech.policy;

import com.lydevtech.agritech.config.SubsidyPolicyProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Besoin 5 : declenchement du controle anti-fraude aux engrais.
 *
 * <p>Isolee du moteur de calcul parce qu'elle repond a une autre question : le
 * moteur decide <em>combien</em>, cette politique decide <em>si le versement
 * doit etre controle</em>. Elle ne fait que trancher ; la notification et le
 * changement de statut relevent du service.</p>
 */
@Component
@RequiredArgsConstructor
public class FraudAuditPolicy {

    private final SubsidyPolicyProperties policy;

    /** Vrai si le montant alloue depasse strictement le seuil de controle. */
    public boolean requiresOnSiteAudit(BigDecimal finalAmount) {
        return finalAmount.compareTo(policy.auditThreshold()) > 0;
    }

    /** Motif transmis a l'Inspection Phytosanitaire. */
    public String auditReason(BigDecimal finalAmount) {
        return "Montant alloue de %s XOF superieur au seuil de controle de %s XOF"
                .formatted(finalAmount.toPlainString(), policy.auditThreshold().toPlainString());
    }
}
