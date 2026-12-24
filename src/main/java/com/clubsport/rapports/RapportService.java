package com.clubsport.rapports;

import com.clubsport.assistance.AssistanceContributionRepository;
import com.clubsport.cotisations.CotisationRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class RapportService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private final CotisationRepository cotisationRepository;
    private final AssistanceContributionRepository assistanceRepository;

    public RapportService(
            CotisationRepository cotisationRepository,
            AssistanceContributionRepository assistanceRepository) {
        this.cotisationRepository = cotisationRepository;
        this.assistanceRepository = assistanceRepository;
    }

    public RapportMensuel rapportMensuel(YearMonth periode) {
        LocalDate debut = periode.atDay(1);
        LocalDate finExclusive = periode.plusMonths(1).atDay(1);
        Map<Long, LigneMensuelleEnCours> lignes = new LinkedHashMap<>();

        for (RapportCotisationMensuelMembre ligne
                : cotisationRepository.findMonthlyTotals(debut, finExclusive)) {
            lignes.put(ligne.membreId(), new LigneMensuelleEnCours(
                    ligne.membreId(), ligne.nom(), ligne.prenom(), ligne.montant(), ZERO));
        }
        for (RapportAssistanceMensuelMembre ligne
                : assistanceRepository.findMonthlyTotalsByPaymentDate(debut, finExclusive)) {
            LigneMensuelleEnCours existante = lignes.get(ligne.membreId());
            lignes.put(ligne.membreId(), existante == null
                    ? new LigneMensuelleEnCours(
                            ligne.membreId(), ligne.nom(), ligne.prenom(), ZERO, ligne.montant())
                    : new LigneMensuelleEnCours(
                            existante.membreId(), existante.nom(), existante.prenom(),
                            existante.cotisations(), ligne.montant()));
        }

        List<RapportMensuelLigne> resultats = lignes.values().stream()
                .map(ligne -> new RapportMensuelLigne(
                        ligne.membreId(), ligne.nom(), ligne.prenom(),
                        ligne.cotisations(), ligne.assistances()))
                .sorted(Comparator.comparing(RapportMensuelLigne::nom, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(RapportMensuelLigne::prenom, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(RapportMensuelLigne::membreId))
                .toList();
        BigDecimal totalCotisations = resultats.stream()
                .map(RapportMensuelLigne::cotisations).reduce(ZERO, BigDecimal::add);
        BigDecimal totalAssistances = resultats.stream()
                .map(RapportMensuelLigne::assistances).reduce(ZERO, BigDecimal::add);
        return new RapportMensuel(
                resultats, totalCotisations, totalAssistances, totalCotisations.add(totalAssistances));
    }

    public RapportJournalier rapportJournalier(LocalDate date) {
        List<RapportJournalierLigne> lignes = new ArrayList<>(
                cotisationRepository.findDailyPayments(date));
        assistanceRepository.findDailyPaymentsByPaymentDate(date).stream()
                .map(ligne -> new RapportJournalierLigne(
                        ligne.membreId(), ligne.nom(), ligne.prenom(), "Assistance",
                        ligne.typeEvenement().getLibelle() + " — " + ligne.beneficiaire(),
                        ligne.montant()))
                .forEach(lignes::add);

        lignes.sort(Comparator.comparing(RapportJournalierLigne::nom, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(RapportJournalierLigne::prenom, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(RapportJournalierLigne::type));

        BigDecimal totalCotisations = lignes.stream()
                .filter(ligne -> ligne.type().equals("Cotisation"))
                .map(RapportJournalierLigne::montant).reduce(ZERO, BigDecimal::add);
        BigDecimal totalAssistances = lignes.stream()
                .filter(ligne -> ligne.type().equals("Assistance"))
                .map(RapportJournalierLigne::montant).reduce(ZERO, BigDecimal::add);
        return new RapportJournalier(
                List.copyOf(lignes), totalCotisations, totalAssistances,
                totalCotisations.add(totalAssistances));
    }

    private record LigneMensuelleEnCours(
            Long membreId, String nom, String prenom, BigDecimal cotisations, BigDecimal assistances) {
    }
}
