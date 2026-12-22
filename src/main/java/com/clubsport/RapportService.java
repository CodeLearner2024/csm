package com.clubsport;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class RapportService {

    private final CotisationRepository cotisationRepository;

    public RapportService(CotisationRepository cotisationRepository) {
        this.cotisationRepository = cotisationRepository;
    }

    public RapportCotisations rapportMensuel(YearMonth periode) {
        LocalDate debut = periode.atDay(1);
        LocalDate finExclusive = periode.plusMonths(1).atDay(1);
        List<RapportCotisationLigne> lignes = cotisationRepository.findMonthlyTotals(debut, finExclusive);
        return summarize(lignes);
    }

    public RapportCotisations rapportJournalier(LocalDate date) {
        return summarize(cotisationRepository.findDailyTotals(date));
    }

    private RapportCotisations summarize(List<RapportCotisationLigne> lignes) {
        BigDecimal total = lignes.stream()
                .map(RapportCotisationLigne::montant)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new RapportCotisations(lignes, total, lignes.size());
    }
}
