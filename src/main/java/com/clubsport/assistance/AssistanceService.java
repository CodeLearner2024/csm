package com.clubsport.assistance;

import com.clubsport.membres.Membre;
import com.clubsport.membres.MembreRepository;
import com.clubsport.tracabilite.ActionJournal;
import com.clubsport.tracabilite.ContexteJournal;
import com.clubsport.tracabilite.EntiteJournal;
import com.clubsport.tracabilite.JournalActionService;

import org.springframework.http.HttpStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional
public class AssistanceService {

    private final EvenementRepository evenementRepository;
    private final AssistanceContributionRepository contributionRepository;
    private final MembreRepository membreRepository;
    private final JournalActionService journalActionService;

    public AssistanceService(
            EvenementRepository evenementRepository,
            AssistanceContributionRepository contributionRepository,
            MembreRepository membreRepository,
            JournalActionService journalActionService) {
        this.evenementRepository = evenementRepository;
        this.contributionRepository = contributionRepository;
        this.membreRepository = membreRepository;
        this.journalActionService = journalActionService;
    }

    @Transactional(readOnly = true)
    public List<EvenementTotal> findEvenements(EvenementStatut statut) {
        List<Evenement> evenements = evenementRepository.findByStatutOrderByDateEvenementDescIdDesc(statut);
        if (evenements.isEmpty()) {
            return List.of();
        }

        List<Long> ids = evenements.stream().map(Evenement::getId).toList();
        Map<Long, BigDecimal> totals = contributionRepository.findTotalsByEventIds(ids).stream()
                .collect(Collectors.toMap(EvenementTotalParId::evenementId, EvenementTotalParId::totalCollecte));
        return evenements.stream()
                .map(evenement -> new EvenementTotal(
                        evenement, totals.getOrDefault(evenement.getId(), BigDecimal.ZERO)))
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<EvenementTotal> findEvenements(EvenementStatut statut, Pageable pageable) {
        Page<Evenement> evenements = evenementRepository
                .findByStatutOrderByDateEvenementDescIdDesc(statut, pageable);
        if (evenements.isEmpty()) {
            return evenements.map(evenement -> new EvenementTotal(evenement, BigDecimal.ZERO));
        }

        List<Long> ids = evenements.stream().map(Evenement::getId).toList();
        Map<Long, BigDecimal> totals = contributionRepository.findTotalsByEventIds(ids).stream()
                .collect(Collectors.toMap(EvenementTotalParId::evenementId, EvenementTotalParId::totalCollecte));
        return evenements.map(evenement -> new EvenementTotal(
                evenement, totals.getOrDefault(evenement.getId(), BigDecimal.ZERO)));
    }

    @Transactional(readOnly = true)
    public Evenement findEvenement(long id) {
        return evenementRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Transactional(readOnly = true)
    public List<AssistanceContribution> findContributions(long evenementId) {
        findEvenement(evenementId);
        return contributionRepository.findByEvenement_IdOrderByDateContributionDescIdDesc(evenementId);
    }

    @Transactional(readOnly = true)
    public Page<AssistanceContribution> findContributions(long evenementId, Pageable pageable) {
        findEvenement(evenementId);
        return contributionRepository.findByEvenement_IdOrderByDateContributionDescIdDesc(evenementId, pageable);
    }

    @Transactional(readOnly = true)
    public BigDecimal totalCollecte(long evenementId) {
        findEvenement(evenementId);
        return contributionRepository.sumByEvenementId(evenementId);
    }

    @Transactional(readOnly = true)
    public BigDecimal totalCollecteEvenementsOuverts() {
        return contributionRepository.sumByEvenementStatut(EvenementStatut.OUVERT);
    }

    @Transactional(readOnly = true)
    public long nombreEvenementsOuverts() {
        return evenementRepository.countByStatut(EvenementStatut.OUVERT);
    }

    @Transactional(readOnly = true)
    public List<AssistanceContribution> contributionsByMember(long membreId) {
        return contributionRepository.findByContributeur_IdOrderByDateContributionDescIdDesc(membreId);
    }

    @Transactional(readOnly = true)
    public Page<AssistanceContribution> contributionsByMember(long membreId, Pageable pageable) {
        return contributionRepository.findByContributeur_IdOrderByDateContributionDescIdDesc(membreId, pageable);
    }

    @Transactional(readOnly = true)
    public List<EvenementTotal> evenementsBeneficiaire(long membreId) {
        return evenementRepository.findByBeneficiaireMembre_IdOrderByDateEvenementDescIdDesc(membreId).stream()
                .map(evenement -> new EvenementTotal(
                        evenement, contributionRepository.sumByEvenementId(evenement.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<EvenementTotal> evenementsBeneficiaire(long membreId, Pageable pageable) {
        return evenementRepository
                .findByBeneficiaireMembre_IdOrderByDateEvenementDescIdDesc(membreId, pageable)
                .map(evenement -> new EvenementTotal(
                        evenement, contributionRepository.sumByEvenementId(evenement.getId())));
    }

    public Evenement createEvenement(EvenementForm form) {
        Membre beneficiaire = membreRepository.findById(form.getBeneficiaireId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Le membre bénéficiaire sélectionné n’existe pas."));
        return evenementRepository.save(new Evenement(
                beneficiaire, form.getType(), form.getDateEvenement()));
    }

    public void cloturerEvenement(long id) {
        Evenement evenement = findEvenement(id);
        evenement.cloturer();
        evenementRepository.save(evenement);
    }

    public void creerContribution(AssistanceContributionForm form, ContexteJournal contexte) {
        Evenement evenement = findEvenement(form.getEvenementId());
        if (evenement.getStatut() == EvenementStatut.CLOTURE) {
            throw new EvenementClotureException();
        }
        if (contributionRepository.existsByContributeur_IdAndDateContribution(
                form.getContributeurId(), form.getDateContribution())) {
            throw new AssistanceContributionDejaEnregistreeException();
        }
        Membre contributeur = membreRepository.findById(form.getContributeurId())
                .orElseThrow(() -> new IllegalArgumentException("Le contributeur sélectionné n’existe plus."));
        if (evenement.getBeneficiaireMembre() != null
                && evenement.getBeneficiaireMembre().getId().equals(contributeur.getId())) {
            throw new BeneficiaireContributeurException();
        }
        AssistanceContribution contribution = contributionRepository.save(new AssistanceContribution(
                evenement, contributeur, form.getMontant(), form.getDateContribution()));
        journalActionService.enregistrer(
                EntiteJournal.ASSISTANCE, contribution.getId(), ActionJournal.CREATION,
                contexte, contributeur.getNom() + " " + contributeur.getPrenom(),
                null, contribution.getMontant());
    }

    public void supprimerContribution(long evenementId, long contributionId, ContexteJournal contexte) {
        Evenement evenement = findEvenement(evenementId);
        AssistanceContribution contribution = contributionRepository.findById(contributionId)
                .filter(row -> row.getEvenement().getId().equals(evenement.getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        journalActionService.enregistrer(
                EntiteJournal.ASSISTANCE, contribution.getId(), ActionJournal.SUPPRESSION,
                contexte,
                contribution.getContributeur().getNom() + " " + contribution.getContributeur().getPrenom(),
                contribution.getMontant(), null);
        contributionRepository.delete(contribution);
    }
}
