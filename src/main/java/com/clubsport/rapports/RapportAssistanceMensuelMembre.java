package com.clubsport.rapports;

import java.math.BigDecimal;

public record RapportAssistanceMensuelMembre(
        Long membreId, String nom, String prenom, BigDecimal montant) {
}
