package com.clubsport;

import java.math.BigDecimal;

public record RapportAssistanceMensuelMembre(
        Long membreId, String nom, String prenom, BigDecimal montant) {
}
