package com.lydevtech.agritech.engine;

import com.lydevtech.agritech.domain.model.SubsidyCalculation;
import com.lydevtech.agritech.domain.model.SubsidyContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Applique successivement les regles du bareme a une declaration.
 *
 * <p>Le moteur ne connait aucune regle en particulier : Spring lui injecte
 * toutes les implementations de {@link SubsidyRule}, ordonnees par leur
 * annotation {@code @Order}. Son unique responsabilite est l'enchainement.</p>
 *
 * <p>L'ordre compte : la bonification porte sur la base, la penalite sur la
 * base bonifiee, et le fonds d'urgence s'ajoute apres decote. Il est declare
 * dans {@link com.lydevtech.agritech.engine.rule.RuleOrder}.</p>
 */
@Slf4j
@Component
public class SubsidyCalculationEngine {

    private final List<SubsidyRule> rules;

    public SubsidyCalculationEngine(List<SubsidyRule> rules) {
        this.rules = List.copyOf(rules);
        log.info("Moteur de subvention initialise avec {} regle(s) : {}",
                this.rules.size(), this.rules.stream().map(SubsidyRule::label).toList());
    }

    public SubsidyAssessment assess(SubsidyContext context) {
        SubsidyCalculation calculation = SubsidyCalculation.empty();
        List<String> appliedRules = new ArrayList<>();

        for (SubsidyRule rule : rules) {
            if (!rule.appliesTo(context)) {
                continue;
            }
            calculation = rule.apply(context, calculation);
            appliedRules.add(rule.label());
        }

        return new SubsidyAssessment(calculation, appliedRules);
    }
}
