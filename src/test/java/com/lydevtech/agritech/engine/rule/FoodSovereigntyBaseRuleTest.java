package com.lydevtech.agritech.engine.rule;

import com.lydevtech.agritech.domain.enums.ClimateStatus;
import com.lydevtech.agritech.domain.enums.CropType;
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
 * Besoin 1 : subvention de souverainete alimentaire.
 */
@DisplayName("Regle : subvention de souverainete alimentaire")
class FoodSovereigntyBaseRuleTest {

    private final FoodSovereigntyBaseRule rule =
            new FoodSovereigntyBaseRule(SubsidyPolicyFixture.defaultPolicy());

    @Test
    @DisplayName("s'applique a toute declaration recevable")
    void applies_to_every_declaration() {
        SubsidyContext context = contextFor(CropType.ARACHIDE, "10");

        assertThat(rule.appliesTo(context)).isTrue();
    }

    @Test
    @DisplayName("calcule l'aide d'une culture d'exportation au taux de reference")
    void computes_export_crop_subsidy_at_reference_rate() {
        SubsidyContext context = contextFor(CropType.ARACHIDE, "10");

        SubsidyCalculation calculation = rule.apply(context, SubsidyCalculation.empty());

        assertThat(calculation.baseSubsidy()).isEqualByComparingTo("500000");
    }

    @Test
    @DisplayName("accorde aux cultures vivrieres le double du taux d'exportation")
    void grants_staple_crops_twice_the_export_rate() {
        BigDecimal exportSubsidy = rule.apply(contextFor(CropType.ARACHIDE, "10"), SubsidyCalculation.empty())
                .baseSubsidy();
        BigDecimal stapleSubsidy = rule.apply(contextFor(CropType.MIL, "10"), SubsidyCalculation.empty())
                .baseSubsidy();

        assertThat(stapleSubsidy).isEqualByComparingTo(exportSubsidy.multiply(new BigDecimal("2")));
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(CropType.class)
    @DisplayName("proportionne l'aide a la surface, quelle que soit la culture")
    void scales_with_cultivated_area(CropType cropType) {
        BigDecimal onOneHectare = rule.apply(contextFor(cropType, "1"), SubsidyCalculation.empty())
                .baseSubsidy();
        BigDecimal onFortyHectares = rule.apply(contextFor(cropType, "40"), SubsidyCalculation.empty())
                .baseSubsidy();

        assertThat(onFortyHectares).isEqualByComparingTo(onOneHectare.multiply(new BigDecimal("40")));
    }

    @Test
    @DisplayName("arrondit au franc CFA sur les surfaces fractionnaires")
    void rounds_to_the_nearest_franc() {
        SubsidyContext context = contextFor(CropType.ARACHIDE, "12.345");

        SubsidyCalculation calculation = rule.apply(context, SubsidyCalculation.empty());

        assertThat(calculation.baseSubsidy())
                .isEqualByComparingTo("617250")
                .satisfies(amount -> assertThat(amount.scale()).isZero());
    }

    private SubsidyContext contextFor(CropType cropType, String hectares) {
        return new SubsidyContext(
                aDeclaration().growing(cropType).onHectares(hectares).build(),
                ClimateStatus.NORMAL);
    }
}
