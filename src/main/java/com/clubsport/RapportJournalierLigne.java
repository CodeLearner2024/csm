package com.clubsport;

import java.math.BigDecimal;

public record RapportJournalierLigne(
        Long membreId,
        String nom,
        String prenom,
        String type,
        String evenement,
        BigDecimal montant) {
}
