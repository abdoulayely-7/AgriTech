package com.lydevtech.agritech.engine.rule;

import com.lydevtech.agritech.domain.enums.ClimateStatus;
import com.lydevtech.agritech.domain.enums.CropType;
import com.lydevtech.agritech.domain.model.FarmDeclaration;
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
 * Besoin 3 : penalite de sous-production inexpliquee, et son exception
 * climatique (Besoin 4).
 *
 * <p>Seuil critique de l'arachide dans le bareme de test : 900 kg/ha.</p>
 */
@DisplayName("Regle : penalite de sous-production inexpliquee")
class UnderProductionPenaltyRuleTest {

    private final UnderProductionPenaltyRule rule =
            new UnderProductionPenaltyRule(SubsidyPolicyFixture.defaultPolicy());

    @Test
    @DisplayName("s'applique sous le seuil critique, campagne normale")
    void applies_below_the_critical_yield() {
        SubsidyContext context = new SubsidyContext(underProductive(), ClimateStatus.NORMAL);

        assertThat(rule.appliesTo(context)).isTrue();
    }

    @Test
    @DisplayName("ne s'applique pas au niveau exact du seuil critique")
    void does_not_apply_exactly_at_the_critical_yield() {
        FarmDeclaration atThreshold = aDeclaration()
                .growing(CropType.ARACHIDE)
                .onHectares("10")
                .withDeclaredYield("9000")
                .build();

        assertThat(rule.appliesTo(new SubsidyContext(atThreshold, ClimateStatus.NORMAL))).isFalse();
    }

    @Test
    @DisplayName("ne s'applique pas a une exploitation productive")
    void does_not_apply_to_a_productive_farm() {
        SubsidyContext context = new SubsidyContext(productive(), ClimateStatus.NORMAL);

        assertThat(rule.appliesTo(context)).isFalse();
    }

    @Test
    @DisplayName("s'applique lorsque l'agence meteorologique est injoignable : aucune catastrophe n'est declaree")
    void applies_when_the_climate_agency_is_unreachable() {
        SubsidyContext context = new SubsidyContext(underProductive(), ClimateStatus.INDISPONIBLE);

        assertThat(rule.appliesTo(context)).isTrue();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = ClimateStatus.class,
            names = {"SECHERESSE_MODEREE", "SECHERESSE_SEVERE", "INONDATION"})
    @DisplayName("est annulee par une catastrophe naturelle declaree")
    void is_cancelled_by_a_declared_natural_disaster(ClimateStatus disaster) {
        SubsidyContext context = new SubsidyContext(underProductive(), disaster);

        assertThat(rule.appliesTo(context)).isFalse();
    }

    @Test
    @DisplayName("ampute de 50% la subvention de base bonifiee")
    void deducts_half_of_the_subsidy_acquired_so_far() {
        SubsidyCalculation acquired = SubsidyCalculation.empty()
                .withBaseSubsidy(new BigDecimal("1000000"))
                .withEcologicalBonus(new BigDecimal("150000"));

        SubsidyCalculation calculation =
                rule.apply(new SubsidyContext(underProductive(), ClimateStatus.NORMAL), acquired);

        assertThat(calculation.underProductionPenalty()).isEqualByComparingTo("575000");
        assertThat(calculation.finalAmount()).isEqualByComparingTo("575000");
    }

    /** 500 kg/ha, sous le seuil critique de l'arachide. */
    private FarmDeclaration underProductive() {
        return aDeclaration()
                .growing(CropType.ARACHIDE)
                .onHectares("10")
                .withDeclaredYield("5000")
                .build();
    }

    /** 2 000 kg/ha, au-dessus du seuil critique de l'arachide. */
    private FarmDeclaration productive() {
        return aDeclaration()
                .growing(CropType.ARACHIDE)
                .onHectares("10")
                .withDeclaredYield("20000")
                .build();
    }
}
