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
 * Besoin 1 : subvention de souverainete alimentaire.
 *
 * <p>Aide de base proportionnelle a la surface exploitee. Les cultures
 * vivrieres beneficient d'un taux par hectare superieur a celui des cultures
 * d'exportation ; le rapport entre les deux taux est fixe par la
 * configuration ministerielle.</p>
 */
@Component
@Order(RuleOrder.FOOD_SOVEREIGNTY_BASE)
@RequiredArgsConstructor
public class FoodSovereigntyBaseRule implements SubsidyRule {

    private final SubsidyPolicyProperties policy;

    @Override
    public String label() {
        return "Subvention de souverainete alimentaire";
    }

    /** Toute declaration recevable ouvre droit a l'aide de base. */
    @Override
    public boolean appliesTo(SubsidyContext context) {
        return true;
    }

    @Override
    public SubsidyCalculation apply(SubsidyContext context, SubsidyCalculation calculation) {
        FarmDeclaration declaration = context.declaration();
        BigDecimal baseSubsidy = policy.ratePerHectare(declaration.cropType())
                .multiply(declaration.cultivatedArea());

        return calculation.withBaseSubsidy(Money.xof(baseSubsidy));
    }
}
