package com.clubsport;

import java.math.BigDecimal;

public record RapportAssistancePaiement(
        Long membreId,
        String nom,
        String prenom,
        TypeEvenement typeEvenement,
        String beneficiaire,
        BigDecimal montant) {
}
