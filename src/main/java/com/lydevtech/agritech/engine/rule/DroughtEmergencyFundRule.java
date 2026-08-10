package com.lydevtech.agritech.engine.rule;

import com.lydevtech.agritech.config.SubsidyPolicyProperties;
import com.lydevtech.agritech.domain.model.Money;
import com.lydevtech.agritech.domain.model.SubsidyCalculation;
import com.lydevtech.agritech.domain.model.SubsidyContext;
import com.lydevtech.agritech.engine.SubsidyRule;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Besoin 4 : fonds d'urgence climatique.
 *
 * <p>Lorsque l'Agence Nationale de Meteorologie confirme un etat de
 * "Secheresse Severe" sur la region, une indemnite forfaitaire s'ajoute au
 * montant final. Elle intervient apres l'eventuelle decote, et n'en subit donc
 * pas les effets.</p>
 */
@Component
@Order(RuleOrder.DROUGHT_EMERGENCY_FUND)
@RequiredArgsConstructor
public class DroughtEmergencyFundRule implements SubsidyRule {

    private final SubsidyPolicyProperties policy;

    @Override
    public String label() {
        return "Fonds d'urgence secheresse severe";
    }

    @Override
    public boolean appliesTo(SubsidyContext context) {
        return context.climateStatus().opensEmergencyFund();
    }

    @Override
    public SubsidyCalculation apply(SubsidyContext context, SubsidyCalculation calculation) {
        return calculation.withClimateCompensation(Money.xof(policy.droughtEmergencyFund()));
    }
}
