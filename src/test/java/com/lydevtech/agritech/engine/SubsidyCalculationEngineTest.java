package com.lydevtech.agritech.engine;

import com.lydevtech.agritech.config.SubsidyPolicyProperties;
import com.lydevtech.agritech.domain.enums.ClimateStatus;
import com.lydevtech.agritech.domain.enums.CropType;
import com.lydevtech.agritech.domain.model.FarmDeclaration;
import com.lydevtech.agritech.domain.model.SubsidyCalculation;
import com.lydevtech.agritech.domain.model.SubsidyContext;
import com.lydevtech.agritech.engine.rule.DroughtEmergencyFundRule;
import com.lydevtech.agritech.engine.rule.FoodSovereigntyBaseRule;
import com.lydevtech.agritech.engine.rule.OrganicTransitionBonusRule;
import com.lydevtech.agritech.engine.rule.UnderProductionPenaltyRule;
import com.lydevtech.agritech.support.SubsidyPolicyFixture;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static com.lydevtech.agritech.support.FarmDeclarationBuilder.CAMPAIGN_DATE;
import static com.lydevtech.agritech.support.FarmDeclarationBuilder.aDeclaration;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Enchainement complet du bareme : verifie que les regles se composent dans le
 * bon ordre, sur les scenarios types attendus par le Ministere.
 */
@DisplayName("Moteur de calcul de subvention")
class SubsidyCalculationEngineTest {

    private static final SubsidyPolicyProperties POLICY = SubsidyPolicyFixture.defaultPolicy();

    private final SubsidyCalculationEngine engine = new SubsidyCalculationEngine(List.of(
            new FoodSovereigntyBaseRule(POLICY),
            new OrganicTransitionBonusRule(POLICY),
            new UnderProductionPenaltyRule(POLICY),
            new DroughtEmergencyFundRule(POLICY)));

    @Test
    @DisplayName("culture d'exportation productive : subvention de base seule")
    void productive_export_crop_only_receives_the_base_subsidy() {
        FarmDeclaration declaration = aDeclaration()
                .growing(CropType.ARACHIDE)
                .onHectares("10")
                .withDeclaredYield("20000")
                .build();

        SubsidyCalculation calculation = assess(declaration, ClimateStatus.NORMAL);

        assertThat(calculation.baseSubsidy()).isEqualByComparingTo("500000");
        assertThat(calculation.ecologicalBonus()).isEqualByComparingTo("0");
        assertThat(calculation.underProductionPenalty()).isEqualByComparingTo("0");
        assertThat(calculation.climateCompensation()).isEqualByComparingTo("0");
        assertThat(calculation.finalAmount()).isEqualByComparingTo("500000");
    }

    @Test
    @DisplayName("culture vivriere certifiee bio : taux double puis bonification de 15%")
    void certified_staple_crop_gets_the_double_rate_and_the_organic_bonus() {
        FarmDeclaration declaration = aDeclaration()
                .growing(CropType.MIL)
                .onHectares("10")
                .withDeclaredYield("10000")
                .certifiedOrganicUntil(CAMPAIGN_DATE.plusMonths(6))
                .build();

        SubsidyCalculation calculation = assess(declaration, ClimateStatus.NORMAL);

        assertThat(calculation.baseSubsidy()).isEqualByComparingTo("1000000");
        assertThat(calculation.ecologicalBonus()).isEqualByComparingTo("150000");
        assertThat(calculation.finalAmount()).isEqualByComparingTo("1150000");
    }

    @Test
    @DisplayName("sous-production inexpliquee : la subvention acquise est amputee de moitie")
    void unexplained_under_production_halves_the_subsidy() {
        SubsidyCalculation calculation = assess(underProductiveGroundnutFarm(), ClimateStatus.NORMAL);

        assertThat(calculation.baseSubsidy()).isEqualByComparingTo("500000");
        assertThat(calculation.underProductionPenalty()).isEqualByComparingTo("250000");
        assertThat(calculation.finalAmount()).isEqualByComparingTo("250000");
    }

    @Test
    @DisplayName("secheresse severe : la decote tombe et le fonds d'urgence s'ajoute")
    void severe_drought_cancels_the_penalty_and_adds_the_emergency_fund() {
        SubsidyCalculation calculation = assess(underProductiveGroundnutFarm(), ClimateStatus.SECHERESSE_SEVERE);

        assertThat(calculation.underProductionPenalty()).isEqualByComparingTo("0");
        assertThat(calculation.climateCompensation()).isEqualByComparingTo("1500000");
        assertThat(calculation.finalAmount()).isEqualByComparingTo("2000000");
    }

    @Test
    @DisplayName("secheresse moderee : la decote tombe, mais sans fonds d'urgence")
    void moderate_drought_only_cancels_the_penalty() {
        SubsidyCalculation calculation = assess(underProductiveGroundnutFarm(), ClimateStatus.SECHERESSE_MODEREE);

        assertThat(calculation.underProductionPenalty()).isEqualByComparingTo("0");
        assertThat(calculation.climateCompensation()).isEqualByComparingTo("0");
        assertThat(calculation.finalAmount()).isEqualByComparingTo("500000");
    }

    @Test
    @DisplayName("la decote porte sur la subvention bonifiee, pas sur la seule base")
    void the_penalty_applies_to_the_bonused_subsidy() {
        FarmDeclaration declaration = aDeclaration()
                .growing(CropType.MIL)
                .onHectares("10")
                .withDeclaredYield("5000")
                .certifiedOrganicUntil(CAMPAIGN_DATE.plusMonths(6))
                .build();

        SubsidyCalculation calculation = assess(declaration, ClimateStatus.NORMAL);

        assertThat(calculation.subtotalBeforePenalty()).isEqualByComparingTo("1150000");
        assertThat(calculation.underProductionPenalty()).isEqualByComparingTo("575000");
        assertThat(calculation.finalAmount()).isEqualByComparingTo("575000");
    }

    @Test
    @DisplayName("trace les regles effectivement appliquees")
    void records_the_rules_that_were_applied() {
        SubsidyAssessment assessment = engine.assess(
                new SubsidyContext(underProductiveGroundnutFarm(), ClimateStatus.SECHERESSE_SEVERE));

        assertThat(assessment.appliedRules()).containsExactly(
                "Subvention de souverainete alimentaire",
                "Fonds d'urgence secheresse severe");
    }

    @Test
    @DisplayName("accueille une nouvelle aide sans modification du moteur")
    void accepts_a_new_rule_without_changing_the_engine() {
        SubsidyRule youngFarmerSupport = new SubsidyRule() {
            @Override
            public String label() {
                return "Aide a l'installation des jeunes agriculteurs";
            }

            @Override
            public boolean appliesTo(SubsidyContext context) {
                return true;
            }

            @Override
            public SubsidyCalculation apply(SubsidyContext context, SubsidyCalculation calculation) {
                return calculation.withClimateCompensation(
                        calculation.climateCompensation().add(new BigDecimal("250000")));
            }
        };

        List<SubsidyRule> extendedRules = new ArrayList<>(List.of(
                new FoodSovereigntyBaseRule(POLICY),
                new OrganicTransitionBonusRule(POLICY),
                new UnderProductionPenaltyRule(POLICY),
                new DroughtEmergencyFundRule(POLICY)));
        extendedRules.add(youngFarmerSupport);

        SubsidyAssessment assessment = new SubsidyCalculationEngine(extendedRules).assess(
                new SubsidyContext(productiveGroundnutFarm(), ClimateStatus.NORMAL));

        assertThat(assessment.calculation().finalAmount()).isEqualByComparingTo("750000");
        assertThat(assessment.appliedRules()).contains("Aide a l'installation des jeunes agriculteurs");
    }

    private SubsidyCalculation assess(FarmDeclaration declaration, ClimateStatus climateStatus) {
        return engine.assess(new SubsidyContext(declaration, climateStatus)).calculation();
    }

    /** 500 kg/ha, sous le seuil critique de 900 kg/ha de l'arachide. */
    private FarmDeclaration underProductiveGroundnutFarm() {
        return aDeclaration()
                .growing(CropType.ARACHIDE)
                .onHectares("10")
                .withDeclaredYield("5000")
                .build();
    }

    private FarmDeclaration productiveGroundnutFarm() {
        return aDeclaration()
                .growing(CropType.ARACHIDE)
                .onHectares("10")
                .withDeclaredYield("20000")
                .build();
    }
}
