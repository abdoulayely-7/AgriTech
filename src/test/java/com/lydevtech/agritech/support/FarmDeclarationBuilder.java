package com.lydevtech.agritech.support;

import com.lydevtech.agritech.domain.enums.CropType;
import com.lydevtech.agritech.domain.model.FarmDeclaration;
import com.lydevtech.agritech.domain.model.OrganicCertification;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Constructeur de declarations pour les tests.
 *
 * <p>Chaque test ne precise que ce qui l'interesse ; le reste vient de valeurs
 * par defaut volontairement neutres (culture d'exportation, rendement au-dessus
 * du seuil critique, aucune certification). Un test qui echoue designe alors
 * sans ambiguite la donnee qu'il a lui-meme posee.</p>
 */
public final class FarmDeclarationBuilder {

    public static final LocalDate CAMPAIGN_DATE = LocalDate.of(2026, 6, 15);

    private String farmerRegistrationNumber = "SN-2026-004512";
    private String farmerName = "Aminata Ndiaye";
    private String region = "Kaolack";
    private CropType cropType = CropType.ARACHIDE;
    private BigDecimal cultivatedArea = new BigDecimal("10");
    private BigDecimal declaredYield = new BigDecimal("20000");
    private OrganicCertification organicCertification;
    private LocalDate declarationDate = CAMPAIGN_DATE;

    private FarmDeclarationBuilder() {
    }

    public static FarmDeclarationBuilder aDeclaration() {
        return new FarmDeclarationBuilder();
    }

    public FarmDeclarationBuilder withRegistrationNumber(String farmerRegistrationNumber) {
        this.farmerRegistrationNumber = farmerRegistrationNumber;
        return this;
    }

    public FarmDeclarationBuilder inRegion(String region) {
        this.region = region;
        return this;
    }

    public FarmDeclarationBuilder growing(CropType cropType) {
        this.cropType = cropType;
        return this;
    }

    public FarmDeclarationBuilder onHectares(String cultivatedArea) {
        this.cultivatedArea = new BigDecimal(cultivatedArea);
        return this;
    }

    /** Production totale declaree, en kilogrammes. */
    public FarmDeclarationBuilder withDeclaredYield(String declaredYield) {
        this.declaredYield = new BigDecimal(declaredYield);
        return this;
    }

    public FarmDeclarationBuilder certifiedOrganicUntil(LocalDate validUntil) {
        this.organicCertification = new OrganicCertification("BIO-SN-2026-0871", validUntil);
        return this;
    }

    public FarmDeclarationBuilder declaredOn(LocalDate declarationDate) {
        this.declarationDate = declarationDate;
        return this;
    }

    public FarmDeclaration build() {
        return new FarmDeclaration(farmerRegistrationNumber, farmerName, region, cropType,
                cultivatedArea, declaredYield, organicCertification, declarationDate);
    }
}
