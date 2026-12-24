package com.clubsport.assistance;

import com.clubsport.rapports.RapportAssistanceMensuelMembre;
import com.clubsport.rapports.RapportAssistancePaiement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface AssistanceContributionRepository extends JpaRepository<AssistanceContribution, Long> {

    List<AssistanceContribution> findByEvenement_IdOrderByDateContributionDescIdDesc(Long evenementId);

    Page<AssistanceContribution> findByEvenement_IdOrderByDateContributionDescIdDesc(
            Long evenementId, Pageable pageable);

    List<AssistanceContribution> findByContributeur_IdOrderByDateContributionDescIdDesc(Long contributeurId);

    Page<AssistanceContribution> findByContributeur_IdOrderByDateContributionDescIdDesc(
            Long contributeurId, Pageable pageable);

    boolean existsByContributeur_IdAndDateContribution(Long contributeurId, LocalDate dateContribution);

    @Query("select coalesce(sum(c.montant), 0) from AssistanceContribution c where c.evenement.id = :evenementId")
    BigDecimal sumByEvenementId(@Param("evenementId") Long evenementId);

    @Query("""
            select new com.clubsport.assistance.EvenementTotalParId(c.evenement.id, sum(c.montant))
            from AssistanceContribution c
            where c.evenement.id in :evenementIds
            group by c.evenement.id
            """)
    List<EvenementTotalParId> findTotalsByEventIds(@Param("evenementIds") List<Long> evenementIds);

    @Query("""
            select coalesce(sum(c.montant), 0)
            from AssistanceContribution c
            where c.evenement.statut = :statut
            """)
    BigDecimal sumByEvenementStatut(@Param("statut") EvenementStatut statut);

    @Query("""
            select new com.clubsport.rapports.RapportAssistanceMensuelMembre(
                m.id, m.nom, m.prenom, sum(c.montant))
            from AssistanceContribution c
            join c.contributeur m
            where c.dateContribution >= :debut and c.dateContribution < :finExclusive
            group by m.id, m.nom, m.prenom
            order by m.nom, m.prenom, m.id
            """)
    List<RapportAssistanceMensuelMembre> findMonthlyTotalsByPaymentDate(
            @Param("debut") LocalDate debut,
            @Param("finExclusive") LocalDate finExclusive);

    @Query("""
            select new com.clubsport.rapports.RapportAssistancePaiement(
                m.id, m.nom, m.prenom, e.type, e.beneficiaire, c.montant)
            from AssistanceContribution c
            join c.contributeur m
            join c.evenement e
            where c.dateContribution = :date
            order by m.nom, m.prenom, c.id
            """)
    List<RapportAssistancePaiement> findDailyPaymentsByPaymentDate(
            @Param("date") LocalDate date);
}
