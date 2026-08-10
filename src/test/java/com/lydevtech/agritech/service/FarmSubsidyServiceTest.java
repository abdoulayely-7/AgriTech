package com.lydevtech.agritech.service;

import com.lydevtech.agritech.config.SubsidyPolicyProperties;
import com.lydevtech.agritech.domain.enums.AllocationStatus;
import com.lydevtech.agritech.domain.enums.ClimateStatus;
import com.lydevtech.agritech.domain.enums.CropType;
import com.lydevtech.agritech.domain.exception.BusinessException;
import com.lydevtech.agritech.domain.model.FarmDeclaration;
import com.lydevtech.agritech.domain.model.SubsidyResult;
import com.lydevtech.agritech.domain.port.ClimateAgencyPort;
import com.lydevtech.agritech.domain.port.PhytosanitaryInspectionPort;
import com.lydevtech.agritech.engine.SubsidyCalculationEngine;
import com.lydevtech.agritech.engine.rule.DroughtEmergencyFundRule;
import com.lydevtech.agritech.engine.rule.FoodSovereigntyBaseRule;
import com.lydevtech.agritech.engine.rule.OrganicTransitionBonusRule;
import com.lydevtech.agritech.engine.rule.UnderProductionPenaltyRule;
import com.lydevtech.agritech.policy.FraudAuditPolicy;
import com.lydevtech.agritech.support.SubsidyPolicyFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static com.lydevtech.agritech.support.FarmDeclarationBuilder.aDeclaration;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Orchestration de l'instruction : collecte climatique (Besoin 4), delegation
 * du calcul et declenchement du controle anti-fraude (Besoin 5).
 *
 * <p>Le moteur est ici le vrai moteur, seules les dependances externes sont
 * simulees : le test verifie l'enchainement, pas une seconde fois les
 * montants.</p>
 */
@DisplayName("Instruction d'une declaration")
class FarmSubsidyServiceTest {

    private static final SubsidyPolicyProperties POLICY = SubsidyPolicyFixture.defaultPolicy();

    private ClimateAgencyPort climateAgency;
    private PhytosanitaryInspectionPort phytosanitaryInspection;
    private FarmSubsidyService service;

    @BeforeEach
    void setUp() {
        climateAgency = mock(ClimateAgencyPort.class);
        phytosanitaryInspection = mock(PhytosanitaryInspectionPort.class);

        SubsidyCalculationEngine engine = new SubsidyCalculationEngine(List.of(
                new FoodSovereigntyBaseRule(POLICY),
                new OrganicTransitionBonusRule(POLICY),
                new UnderProductionPenaltyRule(POLICY),
                new DroughtEmergencyFundRule(POLICY)));

        service = new FarmSubsidyService(climateAgency, phytosanitaryInspection, engine,
                new FraudAuditPolicy(POLICY));
    }

    @Test
    @DisplayName("interroge l'agence meteorologique sur la region de l'exploitation")
    void queries_the_climate_agency_for_the_farm_region() {
        when(climateAgency.fetchClimateStatus("Matam")).thenReturn(ClimateStatus.NORMAL);

        service.instruct(aDeclaration().inRegion("Matam").build());

        verify(climateAgency).fetchClimateStatus("Matam");
    }

    @Test
    @DisplayName("accorde la subvention sans controle sous le seuil")
    void grants_the_subsidy_without_audit_below_the_threshold() {
        when(climateAgency.fetchClimateStatus(anyString())).thenReturn(ClimateStatus.NORMAL);

        SubsidyResult result = service.instruct(smallGroundnutFarm());

        assertThat(result.status()).isEqualTo(AllocationStatus.ACCORDEE);
        assertThat(result.finalAmount()).isEqualByComparingTo("500000");
        assertThat(result.auditReference()).isNull();
        verifyNoInteractions(phytosanitaryInspection);
    }

    @Test
    @DisplayName("place l'allocation en attente d'audit au-dela de 10 000 000 XOF")
    void puts_the_allocation_on_hold_above_the_audit_threshold() {
        when(climateAgency.fetchClimateStatus(anyString())).thenReturn(ClimateStatus.NORMAL);
        when(phytosanitaryInspection.requestOnSiteInspection(any(), any(), anyString()))
                .thenReturn("CTRL-2026-000198");

        SubsidyResult result = service.instruct(largeMilletFarm());

        assertThat(result.finalAmount()).isEqualByComparingTo("12000000");
        assertThat(result.status()).isEqualTo(AllocationStatus.EN_ATTENTE_AUDIT);
        assertThat(result.isPendingAudit()).isTrue();
        assertThat(result.auditReference()).isEqualTo("CTRL-2026-000198");
    }

    @Test
    @DisplayName("notifie l'Inspection Phytosanitaire du montant en cause")
    void notifies_the_inspection_with_the_amount_at_stake() {
        when(climateAgency.fetchClimateStatus(anyString())).thenReturn(ClimateStatus.NORMAL);
        when(phytosanitaryInspection.requestOnSiteInspection(any(), any(), anyString()))
                .thenReturn("CTRL-2026-000198");
        FarmDeclaration declaration = largeMilletFarm();

        service.instruct(declaration);

        ArgumentCaptor<BigDecimal> amount = ArgumentCaptor.forClass(BigDecimal.class);
        ArgumentCaptor<String> reason = ArgumentCaptor.forClass(String.class);
        verify(phytosanitaryInspection).requestOnSiteInspection(eq(declaration), amount.capture(), reason.capture());

        assertThat(amount.getValue()).isEqualByComparingTo("12000000");
        assertThat(reason.getValue()).contains("12000000");
    }

    @Test
    @DisplayName("reporte l'etat climatique et le detail financier dans la decision")
    void carries_the_climate_status_and_the_full_breakdown() {
        when(climateAgency.fetchClimateStatus(anyString())).thenReturn(ClimateStatus.SECHERESSE_SEVERE);

        SubsidyResult result = service.instruct(underProductiveGroundnutFarm());

        assertThat(result.climateStatus()).isEqualTo(ClimateStatus.SECHERESSE_SEVERE);
        assertThat(result.baseSubsidy()).isEqualByComparingTo("500000");
        assertThat(result.underProductionPenalty()).isEqualByComparingTo("0");
        assertThat(result.climateCompensation()).isEqualByComparingTo("1500000");
        assertThat(result.finalAmount()).isEqualByComparingTo("2000000");
        assertThat(result.appliedRules()).contains("Fonds d'urgence secheresse severe");
    }

    @Test
    @DisplayName("refuse une declaration portant sur une campagne non achevee")
    void rejects_a_declaration_dated_in_the_future() {
        FarmDeclaration futureDeclaration = aDeclaration()
                .declaredOn(LocalDate.now().plusDays(1))
                .build();

        assertThatThrownBy(() -> service.instruct(futureDeclaration))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("code", "DATE_DECLARATION_FUTURE");

        verifyNoInteractions(climateAgency, phytosanitaryInspection);
    }

    @Test
    @DisplayName("accepte une declaration deposee le jour meme")
    void accepts_a_declaration_dated_today() {
        when(climateAgency.fetchClimateStatus(anyString())).thenReturn(ClimateStatus.NORMAL);

        SubsidyResult result = service.instruct(
                aDeclaration().declaredOn(LocalDate.now()).build());

        assertThat(result.status()).isEqualTo(AllocationStatus.ACCORDEE);
    }

    @Test
    @DisplayName("instruit la declaration meme si l'agence meteorologique est injoignable")
    void instructs_the_declaration_even_when_the_climate_agency_is_down() {
        when(climateAgency.fetchClimateStatus(anyString())).thenReturn(ClimateStatus.INDISPONIBLE);

        SubsidyResult result = service.instruct(smallGroundnutFarm());

        assertThat(result.status()).isEqualTo(AllocationStatus.ACCORDEE);
        assertThat(result.climateStatus()).isEqualTo(ClimateStatus.INDISPONIBLE);
    }

    /** 10 ha d'arachide productifs : 500 000 XOF, sous le seuil de controle. */
    private FarmDeclaration smallGroundnutFarm() {
        return aDeclaration().growing(CropType.ARACHIDE).onHectares("10").withDeclaredYield("20000").build();
    }

    /** 120 ha de mil productifs : 12 000 000 XOF, au-dela du seuil de controle. */
    private FarmDeclaration largeMilletFarm() {
        return aDeclaration().growing(CropType.MIL).onHectares("120").withDeclaredYield("120000").build();
    }

    private FarmDeclaration underProductiveGroundnutFarm() {
        return aDeclaration().growing(CropType.ARACHIDE).onHectares("10").withDeclaredYield("5000").build();
    }
}
