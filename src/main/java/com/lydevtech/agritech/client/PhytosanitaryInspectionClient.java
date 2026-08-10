package com.lydevtech.agritech.client;

import com.lydevtech.agritech.domain.exception.BusinessException;
import com.lydevtech.agritech.domain.model.FarmDeclaration;
import com.lydevtech.agritech.domain.port.PhytosanitaryInspectionPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;

/**
 * Adaptateur HTTP vers le systeme de l'Inspection Phytosanitaire (Besoin 5).
 */
@Slf4j
@Component
public class PhytosanitaryInspectionClient implements PhytosanitaryInspectionPort {

    private final RestClient restClient;

    public PhytosanitaryInspectionClient(RestClient.Builder builder,
                                         @Value("${agritech.client.inspection.base-url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    @Override
    public String requestOnSiteInspection(FarmDeclaration declaration, BigDecimal requestedAmount, String reason) {
        InspectionRequest payload = new InspectionRequest(
                declaration.farmerRegistrationNumber(),
                declaration.region(),
                declaration.cropType().name(),
                declaration.cultivatedArea(),
                requestedAmount,
                reason);

        try {
            InspectionAcknowledgement acknowledgement = restClient.post()
                    .uri("/api/v1/inspections")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(InspectionAcknowledgement.class);

            if (acknowledgement == null || acknowledgement.reference() == null) {
                throw new BusinessException("CONTROLE_SANS_REFERENCE",
                        "L'Inspection Phytosanitaire n'a retourne aucune reference de dossier");
            }
            return acknowledgement.reference();
        } catch (RestClientException e) {
            log.error("Echec de la demande de controle pour la declaration {}",
                    declaration.farmerRegistrationNumber(), e);
            throw new BusinessException("CONTROLE_INDISPONIBLE",
                    "Impossible de declencher le controle phytosanitaire obligatoire", e);
        }
    }

    /** Charge utile transmise a l'Inspection Phytosanitaire. */
    public record InspectionRequest(String farmerRegistrationNumber, String region, String cropType,
                                    BigDecimal cultivatedArea, BigDecimal requestedAmount, String reason) {
    }

    /** Accuse de reception de l'Inspection Phytosanitaire. */
    public record InspectionAcknowledgement(String reference, String scheduledDate) {
    }
}
