package com.clubsport;

import java.math.BigDecimal;

public record RapportCotisationMensuelMembre(
        Long membreId, String nom, String prenom, BigDecimal montant) {
}
