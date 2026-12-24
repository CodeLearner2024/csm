package com.clubsport.rapports;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public class RapportDateForm {

    @NotNull(message = "Veuillez sélectionner une date.")
    private LocalDate date = LocalDate.now();

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }
}
