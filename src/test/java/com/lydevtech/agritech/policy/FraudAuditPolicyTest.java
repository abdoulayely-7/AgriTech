package com.lydevtech.agritech.policy;

import com.lydevtech.agritech.support.SubsidyPolicyFixture;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Besoin 5 : seuil de declenchement du controle anti-fraude.
 *
 * <p>Seuil du bareme de test : 10 000 000 XOF.</p>
 */
@DisplayName("Politique de controle anti-fraude")
class FraudAuditPolicyTest {

    private final FraudAuditPolicy policy = new FraudAuditPolicy(SubsidyPolicyFixture.defaultPolicy());

    @Test
    @DisplayName("declenche un controle au-dela du seuil")
    void requires_an_audit_above_the_threshold() {
        assertThat(policy.requiresOnSiteAudit(new BigDecimal("10000001"))).isTrue();
    }

    @Test
    @DisplayName("ne declenche pas de controle au seuil exact : le depassement doit etre strict")
    void does_not_require_an_audit_exactly_at_the_threshold() {
        assertThat(policy.requiresOnSiteAudit(new BigDecimal("10000000"))).isFalse();
    }

    @Test
    @DisplayName("ne declenche pas de controle sous le seuil")
    void does_not_require_an_audit_below_the_threshold() {
        assertThat(policy.requiresOnSiteAudit(new BigDecimal("9999999"))).isFalse();
    }

    @Test
    @DisplayName("motive la demande de controle par le montant et le seuil")
    void states_both_the_amount_and_the_threshold() {
        assertThat(policy.auditReason(new BigDecimal("12000000")))
                .contains("12000000")
                .contains("10000000");
    }
}
