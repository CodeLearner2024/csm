package com.clubsport.cotisations;

import com.clubsport.membres.Membre;
import com.clubsport.membres.MembreRepository;
import com.clubsport.tracabilite.ActionJournal;
import com.clubsport.tracabilite.ContexteJournal;
import com.clubsport.tracabilite.EntiteJournal;
import com.clubsport.tracabilite.JournalActionService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

@Service
@Transactional
public class CotisationService {

    private final CotisationRepository cotisationRepository;
    private final MembreRepository membreRepository;
    private final JournalActionService journalActionService;

    public CotisationService(
            CotisationRepository cotisationRepository,
            MembreRepository membreRepository,
            JournalActionService journalActionService) {
        this.cotisationRepository = cotisationRepository;
        this.membreRepository = membreRepository;
        this.journalActionService = journalActionService;
    }

    @Transactional(readOnly = true)
    public List<Cotisation> findAll() {
        return cotisationRepository.findAllByOrderByDatePaiementDescIdDesc();
    }

    @Transactional(readOnly = true)
    public List<Cotisation> searchByMemberName(String query) {
        String normalizedQuery = query == null ? "" : query.trim();
        if (normalizedQuery.isEmpty()) {
            return findAll();
        }
        return cotisationRepository
                .findByMembre_NomContainingIgnoreCaseOrMembre_PrenomContainingIgnoreCaseOrderByDatePaiementDescIdDesc(
                        normalizedQuery, normalizedQuery);
    }

    @Transactional(readOnly = true)
    public Page<Cotisation> searchByMemberName(String query, Pageable pageable) {
        String normalizedQuery = query == null ? "" : query.trim();
        return cotisationRepository.rechercher(normalizedQuery, null, pageable);
    }

    @Transactional(readOnly = true)
    public Page<Cotisation> search(String query, LocalDate date, Pageable pageable) {
        String normalizedQuery = query == null ? "" : query.trim();
        return cotisationRepository.rechercher(normalizedQuery, date, pageable);
    }

    @Transactional(readOnly = true)
    public BigDecimal totalMontants() {
        return Optional.ofNullable(cotisationRepository.sumMontants()).orElse(BigDecimal.ZERO);
    }

    @Transactional(readOnly = true)
    public MonthlyContributionChart monthlyTotals(YearMonth currentMonth) {
        YearMonth firstMonth = currentMonth.withMonth(1);
        YearMonth lastMonth = currentMonth.withMonth(12);
        Map<YearMonth, BigDecimal> totals = new TreeMap<>();
        for (int month = 0; month < currentMonth.getMonthValue(); month++) {
            totals.put(firstMonth.plusMonths(month), BigDecimal.ZERO);
        }

        List<CotisationMonthlyTotal> dailyTotals = cotisationRepository.findTotalsByPaymentDate(
                firstMonth.atDay(1),
                lastMonth.plusMonths(1).atDay(1));
        dailyTotals.forEach(dailyTotal -> {
            YearMonth month = YearMonth.from(dailyTotal.datePaiement());
            totals.computeIfPresent(month, (ignored, total) -> total.add(dailyTotal.total()));
        });

        DateTimeFormatter labelFormatter = DateTimeFormatter.ofPattern("MMMM uuuu", Locale.FRENCH);
        List<String> labels = new ArrayList<>(12);
        List<BigDecimal> values = new ArrayList<>(12);
        for (int month = 0; month < 12; month++) {
            YearMonth monthOfYear = firstMonth.plusMonths(month);
            labels.add(monthOfYear.atDay(1).format(labelFormatter));
            values.add(monthOfYear.isAfter(currentMonth) ? null : totals.getOrDefault(monthOfYear, BigDecimal.ZERO));
        }
        return new MonthlyContributionChart(labels, values);
    }

    @Transactional(readOnly = true)
    public Cotisation findById(long id) {
        return cotisationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Transactional(readOnly = true)
    public boolean membreExists(Long membreId) {
        return membreId != null && membreRepository.existsById(membreId);
    }

    public Cotisation create(CotisationForm form, ContexteJournal contexte) {
        if (cotisationRepository.existsByMembre_IdAndDatePaiement(form.getMembreId(), form.getDatePaiement())) {
            throw new CotisationDejaEnregistreeException();
        }
        Membre membre = membreRepository.findById(form.getMembreId())
                .orElseThrow(() -> new IllegalArgumentException("Le membre sélectionné n’existe plus."));
        Cotisation cotisation = cotisationRepository.save(
                new Cotisation(form.getDatePaiement(), membre, form.getMontant()));
        journalActionService.enregistrer(
                EntiteJournal.COTISATION, cotisation.getId(), ActionJournal.CREATION,
                contexte, nomMembre(membre), null, cotisation.getMontant());
        return cotisation;
    }

    public Cotisation update(long id, CotisationForm form, ContexteJournal contexte) {
        Cotisation cotisation = cotisationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        BigDecimal ancienMontant = cotisation.getMontant();
        if (cotisationRepository.existsByMembre_IdAndDatePaiementAndIdNot(
                form.getMembreId(), form.getDatePaiement(), id)) {
            throw new CotisationDejaEnregistreeException();
        }
        Membre membre = membreRepository.findById(form.getMembreId())
                .orElseThrow(() -> new IllegalArgumentException("Le membre sélectionné n’existe plus."));
        cotisation.update(form.getDatePaiement(), membre, form.getMontant());
        Cotisation updated = cotisationRepository.save(cotisation);
        journalActionService.enregistrer(
                EntiteJournal.COTISATION, updated.getId(), ActionJournal.MODIFICATION,
                contexte, nomMembre(membre),
                ancienMontant, updated.getMontant());
        return updated;
    }

    public void delete(long id, ContexteJournal contexte) {
        Cotisation cotisation = cotisationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        journalActionService.enregistrer(
                EntiteJournal.COTISATION, cotisation.getId(), ActionJournal.SUPPRESSION,
                contexte, nomMembre(cotisation.getMembre()), cotisation.getMontant(), null);
        cotisationRepository.delete(cotisation);
    }

    private String nomMembre(Membre membre) {
        return membre.getNom() + " " + membre.getPrenom();
    }
}
