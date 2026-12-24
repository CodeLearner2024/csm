package com.clubsport.rapports;

import java.math.BigDecimal;

public record RapportMensuelLigne(
        Long membreId,
        String nom,
        String prenom,
        BigDecimal cotisations,
        BigDecimal assistances) {

    public BigDecimal total() {
        return cotisations.add(assistances);
    }

    public BigDecimal getTotal() {
        return total();
    }
}
