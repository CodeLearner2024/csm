package com.clubsport.rapports;

import java.math.BigDecimal;
import java.util.List;

public record RapportMensuel(
        List<RapportMensuelLigne> lignes,
        BigDecimal totalCotisations,
        BigDecimal totalAssistances,
        BigDecimal totalGeneral) {
}
