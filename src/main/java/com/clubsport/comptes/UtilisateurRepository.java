package com.clubsport.comptes;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.Optional;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

    @EntityGraph(attributePaths = "membre")
    Optional<Utilisateur> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByMembre_Id(Long membreId);

    @EntityGraph(attributePaths = "membre")
    Optional<Utilisateur> findByMembre_Id(Long membreId);

    void deleteByMembre_Id(Long membreId);
}
