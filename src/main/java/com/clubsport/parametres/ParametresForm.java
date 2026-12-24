package com.clubsport.parametres;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public class ParametresForm {

    @NotBlank(message = "Le nom du club est obligatoire.")
    private String nomClub;

    @NotNull(message = "La date de début du cycle est obligatoire.")
    private LocalDate dateDebutCycle;

    @NotNull(message = "Le montant est obligatoire.")
    @DecimalMin(value = "0.01", message = "Le montant doit être supérieur à 0.")
    private BigDecimal montant;

    public String getNomClub() {
        return nomClub;
    }

    public void setNomClub(String nomClub) {
        this.nomClub = nomClub;
    }

    public LocalDate getDateDebutCycle() {
        return dateDebutCycle;
    }

    public void setDateDebutCycle(LocalDate dateDebutCycle) {
        this.dateDebutCycle = dateDebutCycle;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public void setMontant(BigDecimal montant) {
        this.montant = montant;
    }
}
