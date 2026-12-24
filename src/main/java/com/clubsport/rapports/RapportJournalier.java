package com.clubsport.rapports;

import java.math.BigDecimal;
import java.util.List;

public record RapportJournalier(
        List<RapportJournalierLigne> lignes,
        BigDecimal totalCotisations,
        BigDecimal totalAssistances,
        BigDecimal totalGeneral) {
}
