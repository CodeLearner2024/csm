package com.clubsport.assistance;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;

public class AssistanceContributionForm {

    @NotNull(message = "Veuillez sélectionner un événement.")
    private Long evenementId;

    @NotNull(message = "Veuillez sélectionner un contributeur.")
    private Long contributeurId;

    @NotNull(message = "Le montant est obligatoire.")
    @Positive(message = "Le montant doit être strictement supérieur à zéro.")
    @Digits(integer = 12, fraction = 0, message = "Le montant doit être un nombre entier, sans décimales.")
    private BigDecimal montant;

    @NotNull(message = "La date de la contribution est obligatoire.")
    @PastOrPresent(message = "La date de la contribution ne peut pas être dans le futur.")
    private LocalDate dateContribution = LocalDate.now();

    public Long getEvenementId() {
        return evenementId;
    }

    public void setEvenementId(Long evenementId) {
        this.evenementId = evenementId;
    }

    public Long getContributeurId() {
        return contributeurId;
    }

    public void setContributeurId(Long contributeurId) {
        this.contributeurId = contributeurId;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public void setMontant(BigDecimal montant) {
        this.montant = montant;
    }

    public LocalDate getDateContribution() {
        return dateContribution;
    }

    public void setDateContribution(LocalDate dateContribution) {
        this.dateContribution = dateContribution;
    }
}
