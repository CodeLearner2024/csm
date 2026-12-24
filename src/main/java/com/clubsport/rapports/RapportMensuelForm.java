package com.clubsport.rapports;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public class RapportMensuelForm {

    @NotNull(message = "Veuillez sélectionner un mois.")
    @Min(value = 1, message = "Le mois doit être compris entre 1 et 12.")
    @Max(value = 12, message = "Le mois doit être compris entre 1 et 12.")
    private Integer mois = LocalDate.now().getMonthValue();

    @NotNull(message = "Veuillez saisir une année.")
    @Min(value = 1900, message = "L’année doit être supérieure ou égale à 1900.")
    @Max(value = 9999, message = "L’année doit être inférieure ou égale à 9999.")
    private Integer annee = LocalDate.now().getYear();

    public Integer getMois() {
        return mois;
    }

    public void setMois(Integer mois) {
        this.mois = mois;
    }

    public Integer getAnnee() {
        return annee;
    }

    public void setAnnee(Integer annee) {
        this.annee = annee;
    }
}
