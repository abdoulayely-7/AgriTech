package com.lydevtech.agritech.controller;

import com.lydevtech.agritech.domain.enums.AllocationStatus;
import com.lydevtech.agritech.domain.enums.ClimateStatus;
import com.lydevtech.agritech.domain.exception.BusinessException;
import com.lydevtech.agritech.domain.model.FarmDeclaration;
import com.lydevtech.agritech.domain.model.SubsidyResult;
import com.lydevtech.agritech.exception.GlobalExceptionHandler;
import com.lydevtech.agritech.mapper.FarmMapper;
import com.lydevtech.agritech.service.FarmSubsidyService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrat HTTP du point d'entree de declaration.
 *
 * <p>Le service metier est simule : ce test verifie le contrat expose (codes de
 * statut, forme du corps, validation du payload), pas les montants.</p>
 */
@WebMvcTest(FarmSubsidyController.class)
@Import({FarmMapper.class, GlobalExceptionHandler.class})
@DisplayName("API de declaration de fin de saison")
class FarmSubsidyControllerTest {

    private static final String ENDPOINT = "/api/v1/subsidies/declarations";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FarmSubsidyService farmSubsidyService;

    @Test
    @DisplayName("retourne 201 et le detail financier complet")
    void returns_201_with_the_full_breakdown() throws Exception {
        when(farmSubsidyService.instruct(any(FarmDeclaration.class))).thenReturn(pendingAuditResult());

        mockMvc.perform(post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.farmerRegistrationNumber").value("SN-2026-004512"))
                .andExpect(jsonPath("$.status").value("EN_ATTENTE_AUDIT"))
                .andExpect(jsonPath("$.climateStatus").value("SECHERESSE_SEVERE"))
                .andExpect(jsonPath("$.baseSubsidy").value(12000000))
                .andExpect(jsonPath("$.ecologicalBonus").value(1800000))
                .andExpect(jsonPath("$.underProductionPenalty").value(0))
                .andExpect(jsonPath("$.climateCompensation").value(1500000))
                .andExpect(jsonPath("$.finalAmount").value(15300000))
                .andExpect(jsonPath("$.auditReference").value("CTRL-2026-000198"))
                .andExpect(jsonPath("$.appliedRules", org.hamcrest.Matchers.hasSize(3)));
    }

    @Test
    @DisplayName("rejette en 400 un numero d'immatriculation mal forme")
    void rejects_a_malformed_registration_number() throws Exception {
        mockMvc.perform(post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadWithRegistrationNumber("12345")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Payload invalide"))
                .andExpect(jsonPath("$.errors.farmerRegistrationNumber").exists());
    }

    @Test
    @DisplayName("rejette en 400 une superficie manquante")
    void rejects_a_missing_cultivated_area() throws Exception {
        String payload = """
                {
                  "farmerRegistrationNumber": "SN-2026-004512",
                  "farmerName": "Aminata Ndiaye",
                  "region": "Kaolack",
                  "cropType": "MIL",
                  "declaredYield": 120000,
                  "declarationDate": "%s"
                }
                """.formatted(LocalDate.now().minusMonths(1));

        mockMvc.perform(post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.cultivatedArea").exists());
    }

    @Test
    @DisplayName("traduit une violation de regle metier en 422")
    void translates_a_business_rule_violation_into_422() throws Exception {
        when(farmSubsidyService.instruct(any(FarmDeclaration.class)))
                .thenThrow(new BusinessException("CONTROLE_INDISPONIBLE",
                        "Impossible de declencher le controle phytosanitaire obligatoire"));

        mockMvc.perform(post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload()))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("CONTROLE_INDISPONIBLE"));
    }

    private String validPayload() {
        return payloadWithRegistrationNumber("SN-2026-004512");
    }

    private String payloadWithRegistrationNumber(String registrationNumber) {
        return """
                {
                  "farmerRegistrationNumber": "%s",
                  "farmerName": "Aminata Ndiaye",
                  "region": "Matam",
                  "cropType": "MIL",
                  "cultivatedArea": 120,
                  "declaredYield": 120000,
                  "organicCertification": {
                    "reference": "BIO-SN-2026-0871",
                    "validUntil": "%s"
                  },
                  "declarationDate": "%s"
                }
                """.formatted(registrationNumber, LocalDate.now().plusMonths(6), LocalDate.now().minusMonths(1));
    }

    private SubsidyResult pendingAuditResult() {
        return new SubsidyResult(
                "SN-2026-004512",
                AllocationStatus.EN_ATTENTE_AUDIT,
                ClimateStatus.SECHERESSE_SEVERE,
                new BigDecimal("12000000"),
                new BigDecimal("1800000"),
                BigDecimal.ZERO,
                new BigDecimal("1500000"),
                new BigDecimal("15300000"),
                "CTRL-2026-000198",
                List.of("Subvention de souverainete alimentaire",
                        "Bonification de transition ecologique",
                        "Fonds d'urgence secheresse severe"));
    }
}
