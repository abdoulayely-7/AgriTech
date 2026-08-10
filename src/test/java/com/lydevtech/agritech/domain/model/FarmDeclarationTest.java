package com.lydevtech.agritech.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static com.lydevtech.agritech.support.FarmDeclarationBuilder.CAMPAIGN_DATE;
import static com.lydevtech.agritech.support.FarmDeclarationBuilder.aDeclaration;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Declaration d'exploitation")
class FarmDeclarationTest {

    @Nested
    @DisplayName("Rendement a l'hectare")
    class YieldPerHectare {

        @Test
        @DisplayName("ramene la production totale a la surface exploitee")
        void divides_declared_yield_by_cultivated_area() {
            FarmDeclaration declaration = aDeclaration()
                    .onHectares("10")
                    .withDeclaredYield("12000")
                    .build();

            assertThat(declaration.yieldPerHectare()).isEqualByComparingTo("1200");
        }

        @Test
        @DisplayName("gere les surfaces fractionnaires")
        void handles_fractional_areas() {
            FarmDeclaration declaration = aDeclaration()
                    .onHectares("2.5")
                    .withDeclaredYield("3000")
                    .build();

            assertThat(declaration.yieldPerHectare()).isEqualByComparingTo("1200");
        }
    }

    @Nested
    @DisplayName("Invariants")
    class Invariants {

        @Test
        @DisplayName("refuse une superficie nulle ou negative")
        void rejects_non_positive_area() {
            assertThatThrownBy(() -> aDeclaration().onHectares("0").build())
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("superficie");
        }

        @Test
        @DisplayName("refuse un rendement negatif")
        void rejects_negative_yield() {
            assertThatThrownBy(() -> aDeclaration().withDeclaredYield("-1").build())
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("rendement");
        }

        @Test
        @DisplayName("accepte un rendement nul : une recolte perdue reste une declaration recevable")
        void accepts_zero_yield() {
            FarmDeclaration declaration = aDeclaration().withDeclaredYield("0").build();

            assertThat(declaration.yieldPerHectare()).isEqualByComparingTo(BigDecimal.ZERO);
        }
    }

    @Nested
    @DisplayName("Certification biologique")
    class OrganicCertificationValidity {

        @Test
        @DisplayName("est absente lorsque l'exploitation n'est pas certifiee")
        void is_absent_without_certification() {
            assertThat(aDeclaration().build().hasValidOrganicCertification()).isFalse();
        }

        @Test
        @DisplayName("est valide lorsque le certificat couvre la date de declaration")
        void is_valid_when_certificate_covers_declaration_date() {
            FarmDeclaration declaration = aDeclaration()
                    .certifiedOrganicUntil(CAMPAIGN_DATE.plusMonths(6))
                    .build();

            assertThat(declaration.hasValidOrganicCertification()).isTrue();
        }

        @Test
        @DisplayName("est valide le dernier jour de validite")
        void is_valid_on_the_last_day() {
            FarmDeclaration declaration = aDeclaration()
                    .certifiedOrganicUntil(CAMPAIGN_DATE)
                    .build();

            assertThat(declaration.hasValidOrganicCertification()).isTrue();
        }

        @Test
        @DisplayName("est invalide lorsque le certificat a expire avant la declaration")
        void is_invalid_when_certificate_expired() {
            FarmDeclaration declaration = aDeclaration()
                    .certifiedOrganicUntil(LocalDate.of(2025, 12, 31))
                    .declaredOn(CAMPAIGN_DATE)
                    .build();

            assertThat(declaration.hasValidOrganicCertification()).isFalse();
        }
    }
}
