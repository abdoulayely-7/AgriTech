package com.lydevtech.agritech.engine.rule;

import com.lydevtech.agritech.domain.enums.ClimateStatus;
import com.lydevtech.agritech.domain.model.SubsidyCalculation;
import com.lydevtech.agritech.domain.model.SubsidyContext;
import com.lydevtech.agritech.support.SubsidyPolicyFixture;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static com.lydevtech.agritech.support.FarmDeclarationBuilder.CAMPAIGN_DATE;
import static com.lydevtech.agritech.support.FarmDeclarationBuilder.aDeclaration;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Besoin 2 : bonification de transition ecologique.
 */
@DisplayName("Regle : bonification de transition ecologique")
class OrganicTransitionBonusRuleTest {

    private final OrganicTransitionBonusRule rule =
            new OrganicTransitionBonusRule(SubsidyPolicyFixture.defaultPolicy());

    @Test
    @DisplayName("ne s'applique pas a une exploitation non certifiee")
    void does_not_apply_without_certification() {
        SubsidyContext context = new SubsidyContext(aDeclaration().build(), ClimateStatus.NORMAL);

        assertThat(rule.appliesTo(context)).isFalse();
    }

    @Test
    @DisplayName("ne s'applique pas a un certificat expire")
    void does_not_apply_to_an_expired_certificate() {
        SubsidyContext context = new SubsidyContext(
                aDeclaration().certifiedOrganicUntil(LocalDate.of(2025, 12, 31)).build(),
                ClimateStatus.NORMAL);

        assertThat(rule.appliesTo(context)).isFalse();
    }

    @Test
    @DisplayName("s'applique a un certificat valide pour la campagne")
    void applies_to_a_valid_certificate() {
        assertThat(rule.appliesTo(certifiedContext())).isTrue();
    }

    @Test
    @DisplayName("bonifie la subvention de base de 15%")
    void adds_fifteen_percent_of_the_base_subsidy() {
        SubsidyCalculation base = SubsidyCalculation.empty().withBaseSubsidy(new BigDecimal("1000000"));

        SubsidyCalculation calculation = rule.apply(certifiedContext(), base);

        assertThat(calculation.ecologicalBonus()).isEqualByComparingTo("150000");
    }

    @Test
    @DisplayName("laisse la subvention de base inchangee")
    void leaves_the_base_subsidy_untouched() {
        SubsidyCalculation base = SubsidyCalculation.empty().withBaseSubsidy(new BigDecimal("1000000"));

        SubsidyCalculation calculation = rule.apply(certifiedContext(), base);

        assertThat(calculation.baseSubsidy()).isEqualByComparingTo("1000000");
        assertThat(calculation.subtotalBeforePenalty()).isEqualByComparingTo("1150000");
    }

    private SubsidyContext certifiedContext() {
        return new SubsidyContext(
                aDeclaration().certifiedOrganicUntil(CAMPAIGN_DATE.plusMonths(6)).build(),
                ClimateStatus.NORMAL);
    }
}
