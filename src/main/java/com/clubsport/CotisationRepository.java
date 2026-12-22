package com.clubsport;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface CotisationRepository extends JpaRepository<Cotisation, Long> {

    List<Cotisation> findAllByOrderByDatePaiementDescIdDesc();

    boolean existsByMembre_Id(Long membreId);

    @Query("select sum(c.montant) from Cotisation c")
    BigDecimal sumMontants();

    @Query("""
            select new com.clubsport.RapportCotisationLigne(
                m.id, m.nom, m.prenom, sum(c.montant))
            from Cotisation c
            join c.membre m
            where c.datePaiement >= :debut and c.datePaiement < :finExclusive
            group by m.id, m.nom, m.prenom
            order by m.nom, m.prenom, m.id
            """)
    List<RapportCotisationLigne> findMonthlyTotals(
            @Param("debut") LocalDate debut,
            @Param("finExclusive") LocalDate finExclusive);

    @Query("""
            select new com.clubsport.RapportCotisationLigne(
                m.id, m.nom, m.prenom, sum(c.montant))
            from Cotisation c
            join c.membre m
            where c.datePaiement = :date
            group by m.id, m.nom, m.prenom
            order by m.nom, m.prenom, m.id
            """)
    List<RapportCotisationLigne> findDailyTotals(@Param("date") LocalDate date);
}
