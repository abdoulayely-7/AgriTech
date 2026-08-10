# AgriTech — Moteur d'attribution des subventions agricoles

API REST d'instruction des bilans de fin de saison des exploitations, pour le compte du
Ministère de l'Agriculture : calcul de la subvention de souveraineté alimentaire, des
bonifications écologiques et des indemnités climatiques, puis déclenchement du contrôle
anti-fraude au-delà du seuil réglementaire.

**API-first** · Spring Boot 4.0.7 · Java 17 · Maven · 71 tests.

---

## 1. Démarrage

```bash
./mvnw test          # génère l'API depuis le contrat, puis exécute la suite
./mvnw spring-boot:run
```

- API : `POST http://localhost:8080/api/v1/subsidies/declarations`
- Swagger UI : http://localhost:8080/swagger-ui.html
- Contrat : http://localhost:8080/api/subsidies.yaml

Les deux systèmes tiers (météorologie, inspection phytosanitaire) sont attendus sur
`localhost:8081` et `localhost:8082`. L'application démarre et instruit les déclarations
même s'ils sont absents (voir §5).

---

## 1 bis. API-first

Le contrat [`src/main/resources/static/api/subsidies.yaml`](src/main/resources/static/api/subsidies.yaml)
est la **source de vérité de l'API**. À chaque build, `openapi-generator-maven-plugin`
en produit dans `target/generated-sources/api` :

- `com.lydevtech.agritech.api.SubsidiesApi` — l'interface du controleur (route, verbe,
  codes de statut, annotations de documentation) ;
- `com.lydevtech.agritech.dto.*` — les modèles exposés, avec leurs contraintes de
  validation (`@NotNull`, `@Pattern`, `@DecimalMin`…) dérivées du schéma.

Aucun DTO n'est écrit à la main, et le controleur **implémente** l'interface générée : il
ne porte donc plus une seule annotation web. Modifier la route ou un champ exposé sans
toucher au contrat est impossible — le compilateur le refuse.

```
subsidies.yaml  ──generate──►  SubsidiesApi + dto/*  ──implements──►  FarmSubsidyController
                                                                              │
                                                                        FarmMapper
                                                                              │
                                                                          domaine
```

Swagger UI affiche le fichier `.yaml` lui-même, et non une documentation redécouverte
depuis le code : ce que lit le consommateur est exactement ce qui a été contractualisé.

**Deux conséquences assumées**

1. **Messages de validation** — ils viennent désormais du bundle par défaut de Hibernate
   Validator (localisé) et non de libellés écrits à la main : un schéma OpenAPI exprime
   une contrainte, pas son message.
2. **`declarationDate` non future** — inexprimable en OpenAPI (`format: date` ne borne
   rien). La règle a été remontée dans le domaine et rendue explicite : c'est une règle
   métier de campagne, pas une erreur de syntaxe. Elle répond donc **422** et non 400.

---

## 2. Les cinq besoins, et où ils vivent dans le code

| Besoin | Règle | Implémentation |
|---|---|---|
| 1 | Aide de base à l'hectare, taux **doublé** pour les cultures vivrières | [FoodSovereigntyBaseRule](src/main/java/com/lydevtech/agritech/engine/rule/FoodSovereigntyBaseRule.java) |
| 2 | **+15 %** de la base si certification bio valide | [OrganicTransitionBonusRule](src/main/java/com/lydevtech/agritech/engine/rule/OrganicTransitionBonusRule.java) |
| 3 | **−50 %** si rendement/ha sous le seuil critique et aucune catastrophe déclarée | [UnderProductionPenaltyRule](src/main/java/com/lydevtech/agritech/engine/rule/UnderProductionPenaltyRule.java) |
| 4 | Données climatiques externes ; sécheresse sévère ⇒ pénalité annulée **+ fonds d'urgence** | [ClimateAgencyPort](src/main/java/com/lydevtech/agritech/domain/port/ClimateAgencyPort.java) + [DroughtEmergencyFundRule](src/main/java/com/lydevtech/agritech/engine/rule/DroughtEmergencyFundRule.java) |
| 5 | Au-delà de **10 000 000 XOF** : notification de l'Inspection, statut « en attente d'audit » | [FraudAuditPolicy](src/main/java/com/lydevtech/agritech/policy/FraudAuditPolicy.java) + [FarmSubsidyService](src/main/java/com/lydevtech/agritech/service/FarmSubsidyService.java) |

### Deux lectures explicitées du cahier des charges

1. **« aucune catastrophe naturelle n'est déclarée » (Besoin 3)** — la pénalité tombe pour
   toute catastrophe déclarée par l'agence (sécheresse modérée, sévère, inondation), alors
   que le **fonds d'urgence** du Besoin 4 n'est versé que sur *sécheresse sévère*
   confirmée. Ce sont bien deux effets distincts d'un même appel externe.
2. **Agence injoignable** ⇒ `INDISPONIBLE` : aucune catastrophe n'étant *déclarée*, la
   pénalité de sous-production s'applique normalement. Une panne de l'État ne crée pas de
   droit nouveau, et ne bloque pas l'instruction.

---

## 3. Architecture

```
resources/static/api/subsidies.yaml    ← contrat OpenAPI, source de vérité

domain/          Cœur métier, sans dépendance à Spring
  enums/         CropType (+ CropCategory), ClimateStatus, AllocationStatus
  model/         FarmDeclaration, OrganicCertification, SubsidyCalculation,
                 SubsidyContext, SubsidyResult, Money
  port/          ClimateAgencyPort, PhytosanitaryInspectionPort   ← interfaces sortantes
  exception/     BusinessException
engine/          SubsidyRule (abstraction), SubsidyCalculationEngine, SubsidyAssessment
  rule/          Une classe par besoin + RuleOrder
policy/          FraudAuditPolicy (seuil de contrôle)
service/         FarmSubsidyService — orchestration
client/          Adaptateurs HTTP implémentant les ports
config/          SubsidyPolicyProperties (barème), HttpClientConfiguration
controller/      FarmSubsidyController — implémente l'interface générée
mapper/          FarmMapper — DTO générés ↔ domaine
exception/       GlobalExceptionHandler

api/ dto/        GÉNÉRÉS depuis le contrat, jamais édités
```

Le domaine et le moteur ne connaissent que des interfaces : la direction des dépendances
va toujours de l'infrastructure vers le métier.

---

## 4. Le moteur : ouvert à l'extension, fermé à la modification

Chaque besoin est une implémentation de `SubsidyRule` :

```java
public interface SubsidyRule {
    String label();
    boolean appliesTo(SubsidyContext context);
    SubsidyCalculation apply(SubsidyContext context, SubsidyCalculation calculation);
}
```

`SubsidyCalculationEngine` reçoit **toutes** les implémentations par injection, ordonnées
par `@Order`, et les enchaîne. Il ne cite aucune règle par son nom.

Conséquence concrète : voter une nouvelle aide = ajouter une classe annotée `@Component`.
Ni le moteur, ni le service, ni les règles existantes ne sont touchés. Le test
`accepts_a_new_rule_without_changing_the_engine` en fait la démonstration exécutable.

L'ordre d'application est lui-même une règle métier, déclarée dans
[RuleOrder](src/main/java/com/lydevtech/agritech/engine/rule/RuleOrder.java) :

```
base (100) → bonification (200) → décote (300) → fonds d'urgence (400)
```

La bonification porte sur la base, la décote sur la base **bonifiée**, le fonds d'urgence
s'ajoute **après** décote (il n'en subit donc pas les effets).

### Répartition des responsabilités (SRP)

| Classe | Répond à |
|---|---|
| `SubsidyRule` | « quelle est ma contribution au montant ? » |
| `SubsidyCalculationEngine` | « dans quel ordre appliquer les règles ? » |
| `FraudAuditPolicy` | « ce versement doit-il être contrôlé ? » |
| `FarmSubsidyService` | « qui appeler, et dans quel ordre ? » |
| `FarmMapper` | « comment traduire contrat ↔ domaine ? » |

Aucun montant n'est calculé ailleurs que dans une règle.

---

## 5. Résilience des systèmes tiers

Les deux intégrations n'ont volontairement pas la même politique de panne :

| Système | En cas d'indisponibilité | Pourquoi |
|---|---|---|
| Agence de Météorologie | dégradé en `INDISPONIBLE`, l'instruction continue | une panne de l'État ne doit pas bloquer une subvention |
| Inspection Phytosanitaire | `BusinessException` → **HTTP 422** | l'État ne peut pas engager des fonds au-delà du seuil sans contrôle enregistré |

---

## 6. Barème : aucun montant en dur

Tous les taux, seuils et forfaits sont dans [`application.yaml`](src/main/resources/application.yaml)
sous `agritech.subsidy`, liés à [SubsidyPolicyProperties](src/main/java/com/lydevtech/agritech/config/SubsidyPolicyProperties.java) :

```yaml
agritech:
  subsidy:
    export-crop-rate-per-hectare: 50000   # Besoin 1
    staple-crop-rate-multiplier: 2        # Besoin 1 — vivrières ×2
    organic-bonus-rate: 0.15              # Besoin 2
    under-production-penalty-rate: 0.50   # Besoin 3
    drought-emergency-fund: 1500000       # Besoin 4
    audit-threshold: 10000000             # Besoin 5
    critical-yield-per-hectare:           # Besoin 3, en kg/ha
      MIL: 700
      ARACHIDE: 900
      # ...
```

C'est la réponse directe à « la législation change fréquemment » : réviser un taux ne
demande ni recompilation, ni modification de test. `CropType` ne porte donc qu'une
catégorie réglementaire, jamais un montant.

Les montants sont des `BigDecimal` arrondis au franc CFA (`Money.xof`, `HALF_UP`,
scale 0) : le XOF n'a pas de subdivision, et la somme des postes affichés égale
exactement le montant final.

---

## 7. L'API

Contrat complet : [`subsidies.yaml`](src/main/resources/static/api/subsidies.yaml).

**Requête** — `POST /api/v1/subsidies/declarations`

```json
{
  "farmerRegistrationNumber": "SN-2026-004512",
  "farmerName": "Aminata Ndiaye",
  "region": "Matam",
  "cropType": "MIL",
  "cultivatedArea": 120,
  "declaredYield": 120000,
  "organicCertification": {
    "reference": "BIO-SN-2026-0871",
    "validUntil": "2026-12-31"
  },
  "declarationDate": "2026-06-15"
}
```

`declaredYield` est la **production totale** en kg ; le rendement à l'hectare comparé au
seuil critique en est dérivé (`FarmDeclaration.yieldPerHectare()`).
`organicCertification` est optionnel.

**Réponse** — `201 Created`, détail poste par poste :

```json
{
  "farmerRegistrationNumber": "SN-2026-004512",
  "status": "EN_ATTENTE_AUDIT",
  "climateStatus": "SECHERESSE_SEVERE",
  "baseSubsidy": 12000000,
  "ecologicalBonus": 1800000,
  "underProductionPenalty": 0,
  "climateCompensation": 1500000,
  "finalAmount": 15300000,
  "auditReference": "CTRL-2026-000198",
  "appliedRules": [
    "Subvention de souverainete alimentaire",
    "Bonification de transition ecologique",
    "Fonds d'urgence secheresse severe"
  ]
}
```

`appliedRules` n'est pas du confort : une subvention publique doit pouvoir être justifiée
poste par poste devant l'exploitant comme devant l'auditeur.

**Codes de statut**

| Code | Cas |
|---|---|
| 201 | déclaration instruite (`ACCORDEE` ou `EN_ATTENTE_AUDIT`) |
| 400 | payload invalide — corps RFC 7807 détaillant les champs fautifs |
| 422 | règle métier non respectée (date future, inspection injoignable) |

---

## 8. Tests

```bash
./mvnw test     # 71 tests
```

| Suite | Couvre |
|---|---|
| `FarmDeclarationTest` | invariants, rendement/ha, validité de la certification |
| `FoodSovereigntyBaseRuleTest` | Besoin 1, dont le rapport ×2 vivrière/exportation |
| `OrganicTransitionBonusRuleTest` | Besoin 2, dont le certificat expiré |
| `UnderProductionPenaltyRuleTest` | Besoin 3, seuil exact, annulation par catastrophe |
| `DroughtEmergencyFundRuleTest` | Besoin 4, sur tous les états climatiques |
| `SubsidyCalculationEngineTest` | composition et **ordre** des règles, extensibilité |
| `FraudAuditPolicyTest` | Besoin 5, dépassement strict du seuil |
| `FarmSubsidyServiceTest` | orchestration, notification, statut, panne météo, date future |
| `MeteorologyApiClientTest` / `PhytosanitaryInspectionClientTest` | intégrations HTTP et pannes |
| `FarmSubsidyControllerTest` | respect du contrat (201 / 400 / 422) via les modèles générés |
| `AgriTechApplicationTests` | démarrage et ordre de câblage des règles |

Chaque règle se teste **sans aucun mock** : les données externes lui parviennent déjà
résolues dans le `SubsidyContext`, et elle est pure (aucun appel réseau, aucune écriture).
Les mocks ne servent qu'aux frontières — les deux ports sortants.

Le barème de test est figé dans `SubsidyPolicyFixture`, indépendamment de
`application.yaml` : une révision du barème par le Ministère ne doit pas faire échouer des
tests qui vérifient des *règles*, pas des montants officiels.
