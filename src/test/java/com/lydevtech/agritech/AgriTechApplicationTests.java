package com.lydevtech.agritech;

import com.lydevtech.agritech.config.SubsidyPolicyProperties;
import com.lydevtech.agritech.engine.SubsidyRule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifie que le contexte demarre et que le cablage du moteur est complet :
 * les quatre regles du bareme sont bien decouvertes, et dans l'ordre attendu.
 */
@SpringBootTest
@DisplayName("Demarrage de l'application")
class AgriTechApplicationTests {

    @Autowired
    private List<SubsidyRule> rules;

    @Autowired
    private SubsidyPolicyProperties policy;

    @Test
    @DisplayName("cable les regles du bareme dans l'ordre reglementaire")
    void wires_the_rules_in_regulatory_order() {
        assertThat(rules).extracting(SubsidyRule::label).containsExactly(
                "Subvention de souverainete alimentaire",
                "Bonification de transition ecologique",
                "Penalite de sous-production inexpliquee",
                "Fonds d'urgence secheresse severe");
    }

    @Test
    @DisplayName("charge le bareme publie par le Ministere")
    void loads_the_published_policy() {
        assertThat(policy.organicBonusRate()).isEqualByComparingTo("0.15");
        assertThat(policy.underProductionPenaltyRate()).isEqualByComparingTo("0.50");
        assertThat(policy.auditThreshold()).isEqualByComparingTo("10000000");
        assertThat(policy.criticalYieldFor(com.lydevtech.agritech.domain.enums.CropType.MIL))
                .isEqualByComparingTo("700");
    }
}
