package com.clubsport.comptes;

import com.clubsport.membres.Membre;
import com.clubsport.membres.MembreRepository;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CompteMembreMigration implements ApplicationRunner {

    private static final String MIGRATION_KEY = "member-accounts-v1";

    private final JdbcTemplate jdbcTemplate;
    private final MembreRepository membreRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final UtilisateurService utilisateurService;

    public CompteMembreMigration(
            JdbcTemplate jdbcTemplate,
            MembreRepository membreRepository,
            UtilisateurRepository utilisateurRepository,
            UtilisateurService utilisateurService) {
        this.jdbcTemplate = jdbcTemplate;
        this.membreRepository = membreRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.utilisateurService = utilisateurService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        jdbcTemplate.execute("""
                create table if not exists application_migrations (
                    migration_key varchar(100) primary key
                )
                """);
        jdbcTemplate.execute("""
                alter table utilisateurs
                add column if not exists changement_mot_de_passe_obligatoire boolean default false not null
                """);
        jdbcTemplate.execute("""
                alter table utilisateurs
                add column if not exists echecs_connexion integer default 0 not null
                """);
        jdbcTemplate.execute("""
                alter table utilisateurs
                add column if not exists verrouille_jusqua timestamp
                """);
        Integer completed = jdbcTemplate.query(
                "select count(*) from application_migrations where migration_key = ?",
                resultSet -> resultSet.next() ? resultSet.getInt(1) : 0,
                MIGRATION_KEY);
        if (completed != null && completed > 0) {
            return;
        }

        for (Membre membre : membreRepository.findAll()) {
            Utilisateur utilisateur = utilisateurRepository.findByMembre_Id(membre.getId()).orElse(null);
            if (utilisateur == null) {
                utilisateurService.creerPourMembre(membre);
            } else {
                utilisateurService.reinitialiserMotDePasse(membre.getId());
                utilisateurService.synchroniserEmail(membre);
            }
        }
        jdbcTemplate.update("insert into application_migrations (migration_key) values (?)", MIGRATION_KEY);
    }
}
