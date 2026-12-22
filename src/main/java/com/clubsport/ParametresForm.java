package com.clubsport;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public class ParametresForm {

    @NotNull(message = "La date de début du cycle est obligatoire.")
    private LocalDate dateDebutCycle;

    @NotNull(message = "Le montant est obligatoire.")
    @DecimalMin(value = "0.01", message = "Le montant doit être supérieur à 0.")
    private BigDecimal montant;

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
