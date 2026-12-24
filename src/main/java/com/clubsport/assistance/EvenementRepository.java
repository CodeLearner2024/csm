package com.clubsport.assistance;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface EvenementRepository extends JpaRepository<Evenement, Long> {

    List<Evenement> findByStatutOrderByDateEvenementDescIdDesc(EvenementStatut statut);

    Page<Evenement> findByStatutOrderByDateEvenementDescIdDesc(EvenementStatut statut, Pageable pageable);

    List<Evenement> findByBeneficiaireMembre_IdOrderByDateEvenementDescIdDesc(Long membreId);

    Page<Evenement> findByBeneficiaireMembre_IdOrderByDateEvenementDescIdDesc(
            Long membreId, Pageable pageable);

    long countByStatut(EvenementStatut statut);
}
