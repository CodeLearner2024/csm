package com.clubsport;

import java.math.BigDecimal;

public record RapportCotisationLigne(Long membreId, String nom, String prenom, BigDecimal montant) {
}
