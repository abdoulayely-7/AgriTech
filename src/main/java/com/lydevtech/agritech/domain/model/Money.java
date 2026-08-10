package com.lydevtech.agritech.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Convention d'arrondi monetaire du programme.
 *
 * <p>Le franc CFA n'a pas de subdivision en circulation : tout montant alloue
 * est un entier de XOF. Centraliser l'arrondi ici garantit que la somme des
 * postes affiches egale bien le montant final, sans centimes fantomes.</p>
 */
public final class Money {

    private static final int XOF_SCALE = 0;

    private Money() {
    }

    /** Arrondit un montant brut au franc CFA le plus proche. */
    public static BigDecimal xof(BigDecimal amount) {
        return amount.setScale(XOF_SCALE, RoundingMode.HALF_UP);
    }
}
