package com.lydevtech.agritech.client;

import com.lydevtech.agritech.domain.enums.ClimateStatus;
import com.lydevtech.agritech.domain.port.ClimateAgencyPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Adaptateur HTTP vers l'API de l'Agence Nationale de Meteorologie.
 *
 * <p>Toute indisponibilite est absorbee et traduite en
 * {@link ClimateStatus#INDISPONIBLE} : l'instruction d'une declaration ne doit
 * pas echouer parce qu'un systeme tiers est hors service.</p>
 */
@Slf4j
@Component
public class MeteorologyApiClient implements ClimateAgencyPort {

    private final RestClient restClient;

    public MeteorologyApiClient(RestClient.Builder builder,
                                @Value("${agritech.client.meteorology.base-url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    @Override
    public ClimateStatus fetchClimateStatus(String region) {
        try {
            ClimateReport report = restClient.get()
                    .uri("/api/v1/climate/{region}", region)
                    .retrieve()
                    .body(ClimateReport.class);

            if (report == null || report.status() == null) {
                log.warn("Reponse meteorologique vide pour la region {}", region);
                return ClimateStatus.INDISPONIBLE;
            }
            return report.status();
        } catch (RestClientException e) {
            log.warn("Agence meteorologique injoignable pour la region {} : {}", region, e.getMessage());
            return ClimateStatus.INDISPONIBLE;
        }
    }

    /** Charge utile renvoyee par l'agence meteorologique. */
    public record ClimateReport(String region, ClimateStatus status) {
    }
}
