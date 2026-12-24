package com.clubsport.rapports;

import com.clubsport.assistance.TypeEvenement;

import java.math.BigDecimal;

public record RapportAssistancePaiement(
        Long membreId,
        String nom,
        String prenom,
        TypeEvenement typeEvenement,
        String beneficiaire,
        BigDecimal montant) {
}
