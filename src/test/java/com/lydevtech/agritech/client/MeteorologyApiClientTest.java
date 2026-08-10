package com.lydevtech.agritech.client;

import com.lydevtech.agritech.domain.enums.ClimateStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.http.HttpMethod.GET;

/**
 * Besoin 4 : integration des donnees climatiques externes.
 *
 * <p>Le point sensible n'est pas le cas nominal mais la panne : une agence
 * injoignable ne doit jamais empecher l'instruction d'une declaration.</p>
 */
@DisplayName("Adaptateur : Agence Nationale de Meteorologie")
class MeteorologyApiClientTest {

    private static final String BASE_URL = "http://meteo.gouv.test";

    private RestClient.Builder builder;
    private MockRestServiceServer agency;
    private MeteorologyApiClient client;

    @BeforeEach
    void setUp() {
        builder = RestClient.builder();
        agency = MockRestServiceServer.bindTo(builder).build();
        client = new MeteorologyApiClient(builder, BASE_URL);
    }

    @Test
    @DisplayName("interroge l'agence sur la region et retourne l'etat publie")
    void returns_the_status_published_for_the_region() {
        agency.expect(requestTo(BASE_URL + "/api/v1/climate/Matam"))
                .andExpect(method(GET))
                .andRespond(withSuccess("""
                        {"region":"Matam","status":"SECHERESSE_SEVERE"}
                        """, MediaType.APPLICATION_JSON));

        assertThat(client.fetchClimateStatus("Matam")).isEqualTo(ClimateStatus.SECHERESSE_SEVERE);
        agency.verify();
    }

    @Test
    @DisplayName("retourne INDISPONIBLE lorsque l'agence est en erreur")
    void falls_back_when_the_agency_fails() {
        agency.expect(requestTo(BASE_URL + "/api/v1/climate/Kaolack"))
                .andRespond(withServerError());

        assertThat(client.fetchClimateStatus("Kaolack")).isEqualTo(ClimateStatus.INDISPONIBLE);
    }

    @Test
    @DisplayName("retourne INDISPONIBLE sur une reponse sans etat climatique")
    void falls_back_on_an_incomplete_response() {
        agency.expect(requestTo(BASE_URL + "/api/v1/climate/Fatick"))
                .andRespond(withSuccess("""
                        {"region":"Fatick"}
                        """, MediaType.APPLICATION_JSON));

        assertThat(client.fetchClimateStatus("Fatick")).isEqualTo(ClimateStatus.INDISPONIBLE);
    }
}
