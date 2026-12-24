package com.clubsport.assistance;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public class EvenementForm {

    @NotNull(message = "Veuillez sélectionner un bénéficiaire parmi les membres.")
    private Long beneficiaireId;

    @NotNull(message = "Veuillez sélectionner un type d’événement.")
    private TypeEvenement type;

    @NotNull(message = "La date de l’événement est obligatoire.")
    private LocalDate dateEvenement = LocalDate.now();

    public Long getBeneficiaireId() {
        return beneficiaireId;
    }

    public void setBeneficiaireId(Long beneficiaireId) {
        this.beneficiaireId = beneficiaireId;
    }

    public TypeEvenement getType() {
        return type;
    }

    public void setType(TypeEvenement type) {
        this.type = type;
    }

    public LocalDate getDateEvenement() {
        return dateEvenement;
    }

    public void setDateEvenement(LocalDate dateEvenement) {
        this.dateEvenement = dateEvenement;
    }
}
