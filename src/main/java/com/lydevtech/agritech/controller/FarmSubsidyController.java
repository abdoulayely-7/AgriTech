package com.lydevtech.agritech.controller;

import com.lydevtech.agritech.api.SubsidiesApi;
import com.lydevtech.agritech.domain.model.FarmDeclaration;
import com.lydevtech.agritech.domain.model.SubsidyResult;
import com.lydevtech.agritech.dto.FarmDeclarationRequest;
import com.lydevtech.agritech.dto.FarmSubsidyResponse;
import com.lydevtech.agritech.mapper.FarmMapper;
import com.lydevtech.agritech.service.FarmSubsidyService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

/**
 * Point d'entree de depot des bilans de fin de saison.
 *
 * <p>Implemente {@link SubsidiesApi}, interface generee depuis
 * {@code src/main/resources/api/subsidies.yaml}. Route, codes de statut,
 * validation du payload et documentation viennent du contrat : ce controleur
 * ne porte aucune annotation web, seulement la traduction HTTP vers le
 * domaine.</p>
 */
@RestController
@RequiredArgsConstructor
public class FarmSubsidyController implements SubsidiesApi {

    private final FarmSubsidyService farmSubsidyService;
    private final FarmMapper farmMapper;

    @Override
    public ResponseEntity<FarmSubsidyResponse> submitFarmDeclaration(FarmDeclarationRequest request) {
        FarmDeclaration declaration = farmMapper.toDomain(request);
        SubsidyResult result = farmSubsidyService.instruct(declaration);

        return ResponseEntity.status(HttpStatus.CREATED).body(farmMapper.toResponse(result));
    }
}
