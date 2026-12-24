package com.clubsport.rapports;

import java.math.BigDecimal;

public record RapportJournalierLigne(
        Long membreId,
        String nom,
        String prenom,
        String type,
        String evenement,
        BigDecimal montant) {
}
