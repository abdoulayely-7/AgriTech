package com.lydevtech.agritech.engine;

import com.lydevtech.agritech.domain.model.SubsidyCalculation;
import com.lydevtech.agritech.domain.model.SubsidyContext;

/**
 * Une regle du bareme de subvention : un besoin metier, une implementation.
 *
 * <p>Cette abstraction est le point d'extension du moteur. Une nouvelle aide
 * votee par le Ministere s'ajoute en creant une implementation annotee
 * {@code @Component} : ni {@link SubsidyCalculationEngine}, ni les regles
 * existantes ne sont modifies (principe ouvert/ferme).</p>
 *
 * <p>Une implementation doit rester pure : pas d'appel reseau, pas d'ecriture.
 * Les donnees externes lui parviennent deja resolues dans le
 * {@link SubsidyContext}, ce qui la rend testable sans aucun mock.</p>
 */
public interface SubsidyRule {

    /** Libelle affiche dans le detail de la decision. */
    String label();

    /** Vrai si les conditions d'application de la regle sont reunies. */
    boolean appliesTo(SubsidyContext context);

    /**
     * Retourne un nouveau calcul enrichi de la contribution de la regle.
     * Appelee uniquement lorsque {@link #appliesTo(SubsidyContext)} est vrai.
     */
    SubsidyCalculation apply(SubsidyContext context, SubsidyCalculation calculation);
}
