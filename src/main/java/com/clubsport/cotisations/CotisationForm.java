package com.clubsport.cotisations;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;

public class CotisationForm {

    private Long id;

    @NotNull(message = "La date du paiement est obligatoire.")
    @PastOrPresent(message = "La date du paiement ne peut pas être dans le futur.")
    private LocalDate datePaiement = LocalDate.now();

    @NotNull(message = "Veuillez sélectionner un membre.")
    private Long membreId;

    @NotNull(message = "Le montant est obligatoire.")
    @Positive(message = "Le montant doit être strictement supérieur à zéro.")
    @Digits(integer = 12, fraction = 0, message = "Le montant doit être un nombre entier, sans décimales.")
    private BigDecimal montant;

    public LocalDate getDatePaiement() {
        return datePaiement;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setDatePaiement(LocalDate datePaiement) {
        this.datePaiement = datePaiement;
    }

    public Long getMembreId() {
        return membreId;
    }

    public void setMembreId(Long membreId) {
        this.membreId = membreId;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public void setMontant(BigDecimal montant) {
        this.montant = montant;
    }
}
