package com.clubsport.tracabilite;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@Transactional
public class JournalActionService {

    private final JournalActionRepository journalRepository;

    public JournalActionService(JournalActionRepository journalRepository) {
        this.journalRepository = journalRepository;
    }

    public void enregistrer(
            EntiteJournal entite,
            Long entiteId,
            ActionJournal action,
            ContexteJournal contexte,
            String membre,
            java.math.BigDecimal ancienMontant,
            java.math.BigDecimal nouveauMontant) {
        journalRepository.saveAndFlush(new JournalAction(
                entite, entiteId, action, contexte, membre, ancienMontant, nouveauMontant));
    }

    @Transactional(readOnly = true)
    public Page<JournalAction> rechercher(
            Instant debut,
            Instant finExclusive,
            EntiteJournal entite,
            ActionJournal action,
            String utilisateur,
            Pageable pageable) {
        Specification<JournalAction> specification = (root, query, builder) -> builder.conjunction();
        if (debut != null) {
            specification = specification.and((root, query, builder) ->
                    builder.greaterThanOrEqualTo(root.<Instant>get("dateOperation"), debut));
        }
        if (finExclusive != null) {
            specification = specification.and((root, query, builder) ->
                    builder.lessThan(root.<Instant>get("dateOperation"), finExclusive));
        }
        if (entite != null) {
            specification = specification.and((root, query, builder) ->
                    builder.equal(root.get("entite"), entite));
        }
        if (action != null) {
            specification = specification.and((root, query, builder) ->
                    builder.equal(root.get("action"), action));
        }
        if (utilisateur != null && !utilisateur.isBlank()) {
            String search = "%" + utilisateur.trim().toLowerCase(java.util.Locale.ROOT) + "%";
            specification = specification.and((root, query, builder) ->
                    builder.like(builder.lower(root.get("utilisateur")), search));
        }
        return journalRepository.findAll(specification, pageable);
    }
}
