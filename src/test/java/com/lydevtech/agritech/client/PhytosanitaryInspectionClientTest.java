package com.lydevtech.agritech.client;

import com.lydevtech.agritech.domain.exception.BusinessException;
import com.lydevtech.agritech.domain.model.FarmDeclaration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;

import static com.lydevtech.agritech.support.FarmDeclarationBuilder.aDeclaration;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Besoin 5 : notification de l'Inspection Phytosanitaire.
 *
 * <p>A l'inverse de l'agence meteorologique, une panne est ici bloquante :
 * l'Etat ne peut pas engager des fonds au-dela du seuil sans que le controle
 * soit enregistre.</p>
 */
@DisplayName("Adaptateur : Inspection Phytosanitaire")
class PhytosanitaryInspectionClientTest {

    private static final String BASE_URL = "http://inspection.gouv.test";
    private static final BigDecimal REQUESTED_AMOUNT = new BigDecimal("12000000");

    private MockRestServiceServer inspection;
    private PhytosanitaryInspectionClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        inspection = MockRestServiceServer.bindTo(builder).build();
        client = new PhytosanitaryInspectionClient(builder, BASE_URL);
    }

    @Test
    @DisplayName("transmet le dossier et retourne la reference de controle")
    void submits_the_case_and_returns_the_inspection_reference() {
        inspection.expect(requestTo(BASE_URL + "/api/v1/inspections"))
                .andExpect(method(POST))
                .andExpect(jsonPath("$.farmerRegistrationNumber").value("SN-2026-004512"))
                .andExpect(jsonPath("$.requestedAmount").value(12000000))
                .andRespond(withSuccess("""
                        {"reference":"CTRL-2026-000198","scheduledDate":"2026-07-01"}
                        """, MediaType.APPLICATION_JSON));

        String reference = client.requestOnSiteInspection(declaration(), REQUESTED_AMOUNT, "Depassement du seuil");

        assertThat(reference).isEqualTo("CTRL-2026-000198");
        inspection.verify();
    }

    @Test
    @DisplayName("echoue lorsque l'inspection est indisponible : les fonds ne peuvent pas etre engages")
    void fails_when_the_inspection_service_is_down() {
        inspection.expect(requestTo(BASE_URL + "/api/v1/inspections")).andRespond(withServerError());

        assertThatThrownBy(() -> client.requestOnSiteInspection(declaration(), REQUESTED_AMOUNT, "Depassement du seuil"))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("code", "CONTROLE_INDISPONIBLE");
    }

    @Test
    @DisplayName("echoue lorsque l'inspection ne retourne aucune reference de dossier")
    void fails_when_no_reference_is_returned() {
        inspection.expect(requestTo(BASE_URL + "/api/v1/inspections"))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.requestOnSiteInspection(declaration(), REQUESTED_AMOUNT, "Depassement du seuil"))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("code", "CONTROLE_SANS_REFERENCE");
    }

    private FarmDeclaration declaration() {
        return aDeclaration().withRegistrationNumber("SN-2026-004512").build();
    }
}
