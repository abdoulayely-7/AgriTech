package com.lydevtech.agritech.engine.rule;

import com.lydevtech.agritech.config.SubsidyPolicyProperties;
import com.lydevtech.agritech.domain.model.FarmDeclaration;
import com.lydevtech.agritech.domain.model.Money;
import com.lydevtech.agritech.domain.model.SubsidyCalculation;
import com.lydevtech.agritech.domain.model.SubsidyContext;
import com.lydevtech.agritech.engine.SubsidyRule;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Besoin 3 : penalite de sous-production inexpliquee, et son exception
 * climatique (Besoin 4).
 *
 * <p>Un rendement a l'hectare inferieur au seuil critique publie pour la
 * culture fait suspecter une ferme "fantome" : la subvention acquise est
 * amputee de moitie. La decote tombe des lors qu'une catastrophe naturelle est
 * declaree sur la region par l'agence meteorologique : la sous-production est
 * alors expliquee.</p>
 */
@Component
@Order(RuleOrder.UNDER_PRODUCTION_PENALTY)
@RequiredArgsConstructor
public class UnderProductionPenaltyRule implements SubsidyRule {

    private final SubsidyPolicyProperties policy;

    @Override
    public String label() {
        return "Penalite de sous-production inexpliquee";
    }

    @Override
    public boolean appliesTo(SubsidyContext context) {
        if (context.climateStatus().isDeclaredNaturalDisaster()) {
            return false;
        }
        return isUnderProductive(context.declaration());
    }

    @Override
    public SubsidyCalculation apply(SubsidyContext context, SubsidyCalculation calculation) {
        BigDecimal penalty = calculation.subtotalBeforePenalty()
                .multiply(policy.underProductionPenaltyRate());

        return calculation.withUnderProductionPenalty(Money.xof(penalty));
    }

    private boolean isUnderProductive(FarmDeclaration declaration) {
        BigDecimal criticalYield = policy.criticalYieldFor(declaration.cropType());
        return declaration.yieldPerHectare().compareTo(criticalYield) < 0;
    }
}
