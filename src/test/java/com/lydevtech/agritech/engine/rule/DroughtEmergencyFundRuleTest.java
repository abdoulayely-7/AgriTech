package com.lydevtech.agritech.engine.rule;

import com.lydevtech.agritech.domain.enums.ClimateStatus;
import com.lydevtech.agritech.domain.model.SubsidyCalculation;
import com.lydevtech.agritech.domain.model.SubsidyContext;
import com.lydevtech.agritech.support.SubsidyPolicyFixture;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;

import static com.lydevtech.agritech.support.FarmDeclarationBuilder.aDeclaration;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Besoin 4 : fonds d'urgence climatique.
 */
@DisplayName("Regle : fonds d'urgence secheresse severe")
class DroughtEmergencyFundRuleTest {

    private final DroughtEmergencyFundRule rule =
            new DroughtEmergencyFundRule(SubsidyPolicyFixture.defaultPolicy());

    @Test
    @DisplayName("s'applique sur secheresse severe confirmee")
    void applies_on_confirmed_severe_drought() {
        assertThat(rule.appliesTo(contextFor(ClimateStatus.SECHERESSE_SEVERE))).isTrue();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = ClimateStatus.class, mode = EnumSource.Mode.EXCLUDE, names = "SECHERESSE_SEVERE")
    @DisplayName("ne s'applique a aucun autre etat climatique")
    void does_not_apply_to_any_other_climate_status(ClimateStatus climateStatus) {
        assertThat(rule.appliesTo(contextFor(climateStatus))).isFalse();
    }

    @Test
    @DisplayName("ajoute le forfait d'urgence apres decote, sans le reduire")
    void adds_the_flat_emergency_fund_after_the_penalty() {
        SubsidyCalculation penalised = SubsidyCalculation.empty()
                .withBaseSubsidy(new BigDecimal("1000000"))
                .withUnderProductionPenalty(new BigDecimal("500000"));

        SubsidyCalculation calculation = rule.apply(contextFor(ClimateStatus.SECHERESSE_SEVERE), penalised);

        assertThat(calculation.climateCompensation()).isEqualByComparingTo("1500000");
        assertThat(calculation.finalAmount()).isEqualByComparingTo("2000000");
    }

    private SubsidyContext contextFor(ClimateStatus climateStatus) {
        return new SubsidyContext(aDeclaration().build(), climateStatus);
    }
}
