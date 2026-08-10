package com.lydevtech.agritech.engine.rule;

/**
 * Ordre d'application des regles du bareme.
 *
 * <p>Regroupe ici parce que l'ordre est une regle metier a part entiere : la
 * bonification porte sur la subvention de base, la decote sur la subvention
 * bonifiee, et le fonds d'urgence s'ajoute apres decote. Des constantes espacees
 * laissent la place a l'insertion d'une regle intermediaire.</p>
 */
public final class RuleOrder {

    /** Besoin 1 : subvention de souverainete alimentaire. */
    public static final int FOOD_SOVEREIGNTY_BASE = 100;

    /** Besoin 2 : bonification de transition ecologique. */
    public static final int ORGANIC_TRANSITION_BONUS = 200;

    /** Besoin 3 : penalite de sous-production inexpliquee. */
    public static final int UNDER_PRODUCTION_PENALTY = 300;

    /** Besoin 4 : fonds d'urgence climatique. */
    public static final int DROUGHT_EMERGENCY_FUND = 400;

    private RuleOrder() {
    }
}
