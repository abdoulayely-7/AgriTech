package com.lydevtech.agritech.support;

import com.lydevtech.agritech.config.SubsidyPolicyProperties;
import com.lydevtech.agritech.domain.enums.CropType;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Bareme de reference utilise par les tests.
 *
 * <p>Volontairement fige ici plutot que lu depuis {@code application.yaml} :
 * une revision du bareme par le Ministere ne doit pas faire echouer les tests
 * du moteur, qui verifient des <em>regles</em>, pas des montants officiels.</p>
 */
public final class SubsidyPolicyFixture {

    /** 50 000 XOF/ha pour une culture d'exportation. */
    public static final BigDecimal EXPORT_RATE_PER_HECTARE = new BigDecimal("50000");

    /** Une culture vivriere percoit le double, soit 100 000 XOF/ha. */
    public static final BigDecimal STAPLE_MULTIPLIER = new BigDecimal("2");

    public static final BigDecimal ORGANIC_BONUS_RATE = new BigDecimal("0.15");
    public static final BigDecimal PENALTY_RATE = new BigDecimal("0.50");
    public static final BigDecimal EMERGENCY_FUND = new BigDecimal("1500000");
    public static final BigDecimal AUDIT_THRESHOLD = new BigDecimal("10000000");

    /** Seuils critiques de rendement, en kg/ha. */
    public static final BigDecimal MIL_CRITICAL_YIELD = new BigDecimal("700");
    public static final BigDecimal ARACHIDE_CRITICAL_YIELD = new BigDecimal("900");

    private SubsidyPolicyFixture() {
    }

    public static SubsidyPolicyProperties defaultPolicy() {
        return new SubsidyPolicyProperties(
                EXPORT_RATE_PER_HECTARE,
                STAPLE_MULTIPLIER,
                ORGANIC_BONUS_RATE,
                PENALTY_RATE,
                EMERGENCY_FUND,
                AUDIT_THRESHOLD,
                Map.of(
                        CropType.MIL, MIL_CRITICAL_YIELD,
                        CropType.SORGHO, new BigDecimal("800"),
                        CropType.MAIS, new BigDecimal("1500"),
                        CropType.RIZ, new BigDecimal("2500"),
                        CropType.ARACHIDE, ARACHIDE_CRITICAL_YIELD,
                        CropType.COTON, new BigDecimal("1000"),
                        CropType.ANACARDE, new BigDecimal("600")));
    }
}
