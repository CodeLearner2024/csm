package com.clubsport;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface CotisationRepository extends JpaRepository<Cotisation, Long> {

    List<Cotisation> findAllByOrderByDatePaiementDescIdDesc();

    List<Cotisation> findByMembre_IdOrderByDatePaiementDescIdDesc(Long membreId);

    @Query("""
            select c from Cotisation c
            join c.membre m
            where lower(m.nom) like lower(concat('%', :nom, '%'))
               or lower(m.prenom) like lower(concat('%', :prenom, '%'))
            order by c.datePaiement desc, c.id desc
            """)
    List<Cotisation> findByMembre_NomContainingIgnoreCaseOrMembre_PrenomContainingIgnoreCaseOrderByDatePaiementDescIdDesc(
            @Param("nom") String nom,
            @Param("prenom") String prenom);

    boolean existsByMembre_Id(Long membreId);

    boolean existsByMembre_IdAndDatePaiement(Long membreId, LocalDate datePaiement);

    boolean existsByMembre_IdAndDatePaiementAndIdNot(Long membreId, LocalDate datePaiement, Long id);

    @Query("select sum(c.montant) from Cotisation c")
    BigDecimal sumMontants();

    @Query("""
            select new com.clubsport.CotisationMonthlyTotal(c.datePaiement, sum(c.montant))
            from Cotisation c
            where c.datePaiement >= :debut and c.datePaiement < :finExclusive
            group by c.datePaiement
            order by c.datePaiement
            """)
    List<CotisationMonthlyTotal> findTotalsByPaymentDate(
            @Param("debut") LocalDate debut,
            @Param("finExclusive") LocalDate finExclusive);

    @Query("""
            select new com.clubsport.RapportCotisationMensuelMembre(
                m.id, m.nom, m.prenom, sum(c.montant))
            from Cotisation c
            join c.membre m
            where c.datePaiement >= :debut and c.datePaiement < :finExclusive
            group by m.id, m.nom, m.prenom
            order by m.nom, m.prenom, m.id
            """)
    List<RapportCotisationMensuelMembre> findMonthlyTotals(
            @Param("debut") LocalDate debut,
            @Param("finExclusive") LocalDate finExclusive);

    @Query("""
            select new com.clubsport.RapportJournalierLigne(
                m.id, m.nom, m.prenom, 'Cotisation', '', c.montant)
            from Cotisation c
            join c.membre m
            where c.datePaiement = :date
            order by m.nom, m.prenom, c.id
            """)
    List<RapportJournalierLigne> findDailyPayments(@Param("date") LocalDate date);
}
