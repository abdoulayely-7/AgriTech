package com.lydevtech.agritech.mapper;

import com.lydevtech.agritech.domain.enums.CropType;
import com.lydevtech.agritech.domain.model.FarmDeclaration;
import com.lydevtech.agritech.domain.model.OrganicCertification;
import com.lydevtech.agritech.domain.model.SubsidyResult;
import com.lydevtech.agritech.dto.FarmDeclarationRequest;
import com.lydevtech.agritech.dto.FarmSubsidyResponse;
import com.lydevtech.agritech.dto.OrganicCertificationRequest;
import org.springframework.stereotype.Component;

/**
 * Traduction entre les modeles generes depuis le contrat OpenAPI et le domaine.
 *
 * <p>Cette frontiere est ce qui rend l'approche API-first tenable : les enums du
 * contrat et ceux du domaine sont deux vocabulaires distincts, qui se trouvent
 * aujourd'hui coincider. Une version 2 de l'API pourra renommer un statut sans
 * qu'une seule regle de calcul soit modifiee, et inversement.</p>
 */
@Component
public class FarmMapper {

    public FarmDeclaration toDomain(FarmDeclarationRequest request) {
        return new FarmDeclaration(
                request.getFarmerRegistrationNumber(),
                request.getFarmerName(),
                request.getRegion(),
                CropType.valueOf(request.getCropType().getValue()),
                request.getCultivatedArea(),
                request.getDeclaredYield(),
                toDomain(request.getOrganicCertification()),
                request.getDeclarationDate());
    }

    public FarmSubsidyResponse toResponse(SubsidyResult result) {
        return new FarmSubsidyResponse(
                result.farmerRegistrationNumber(),
                FarmSubsidyResponse.StatusEnum.fromValue(result.status().name()),
                FarmSubsidyResponse.ClimateStatusEnum.fromValue(result.climateStatus().name()),
                result.baseSubsidy(),
                result.ecologicalBonus(),
                result.underProductionPenalty(),
                result.climateCompensation(),
                result.finalAmount(),
                result.appliedRules())
                .auditReference(result.auditReference());
    }

    private OrganicCertification toDomain(OrganicCertificationRequest certification) {
        return certification == null
                ? null
                : new OrganicCertification(certification.getReference(), certification.getValidUntil());
    }
}
