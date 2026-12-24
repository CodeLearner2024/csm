package com.clubsport.rapports;

import java.math.BigDecimal;

public record RapportCotisationMensuelMembre(
        Long membreId, String nom, String prenom, BigDecimal montant) {
}
