package com.lydevtech.agritech.engine.rule;

import com.lydevtech.agritech.config.SubsidyPolicyProperties;
import com.lydevtech.agritech.domain.model.Money;
import com.lydevtech.agritech.domain.model.SubsidyCalculation;
import com.lydevtech.agritech.domain.model.SubsidyContext;
import com.lydevtech.agritech.engine.SubsidyRule;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Besoin 2 : bonification de transition ecologique.
 *
 * <p>Une certification "Agriculture Biologique" valide a la date de la
 * declaration ouvre droit a un forfait de 15% de la subvention de base. Un
 * certificat expire est sans effet : la validite est evaluee par
 * {@link com.lydevtech.agritech.domain.model.OrganicCertification}.</p>
 */
@Component
@Order(RuleOrder.ORGANIC_TRANSITION_BONUS)
@RequiredArgsConstructor
public class OrganicTransitionBonusRule implements SubsidyRule {

    private final SubsidyPolicyProperties policy;

    @Override
    public String label() {
        return "Bonification de transition ecologique";
    }

    @Override
    public boolean appliesTo(SubsidyContext context) {
        return context.declaration().hasValidOrganicCertification();
    }

    @Override
    public SubsidyCalculation apply(SubsidyContext context, SubsidyCalculation calculation) {
        BigDecimal bonus = calculation.baseSubsidy().multiply(policy.organicBonusRate());

        return calculation.withEcologicalBonus(Money.xof(bonus));
    }
}
