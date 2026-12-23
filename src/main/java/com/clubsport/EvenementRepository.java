package com.clubsport;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EvenementRepository extends JpaRepository<Evenement, Long> {

    List<Evenement> findByStatutOrderByDateEvenementDescIdDesc(EvenementStatut statut);

    List<Evenement> findByBeneficiaireMembre_IdOrderByDateEvenementDescIdDesc(Long membreId);

    long countByStatut(EvenementStatut statut);
}
